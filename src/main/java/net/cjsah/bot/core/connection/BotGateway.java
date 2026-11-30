package net.cjsah.bot.core.connection;

import com.google.gson.JsonNull;
import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.api.BotApiClient;
import net.cjsah.bot.core.cache.BotCache;
import net.cjsah.bot.core.config.AppConfig;
import net.cjsah.bot.core.config.AppToken;
import net.cjsah.bot.core.data.dispatch.ReadyPacket;
import net.cjsah.bot.core.data.opcode.HelloPacket;
import net.cjsah.bot.core.data.opcode.LoginPacket;
import net.cjsah.bot.core.data.opcode.SessionResumePacket;
import net.cjsah.bot.core.event.events.ConnectionEvent;
import net.cjsah.bot.core.event.events.ConnectionEvent.State;
import net.cjsah.bot.core.event.Event;
import net.cjsah.bot.core.event.EventBus;
import net.cjsah.bot.core.event.events.BotDispatchEvent;
import net.cjsah.bot.core.event.events.ReconnectRequestedEvent;
import net.cjsah.bot.core.qq.OpEvent;
import net.cjsah.bot.core.qq.Opcode;
import net.cjsah.bot.core.util.CodecUtil;

import java.net.URI;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
public final class BotGateway implements AutoCloseable {
    private static final int RECONNECT_DELAY_MS = 3_000;
    private static final int TOKEN_RETRY_DELAY_MS = 3_000;

    private final EventBus events;
    private final AppConfig config;
    private final ScheduledThreadPoolExecutor control = new ScheduledThreadPoolExecutor(1,
        Thread.ofPlatform().daemon().name("qq-gateway-control").factory());
    private final ExecutorService connectionWorker = Executors.newVirtualThreadPerTaskExecutor();
    private final ExecutorService dispatcher = Executors.newSingleThreadExecutor(Thread.ofVirtual().name("qq-events").factory());
    private final AtomicBoolean stopping = new AtomicBoolean();
    private final AtomicBoolean requestingReconnect = new AtomicBoolean();
    private final CompletableFuture<Void> stopped = new CompletableFuture<>();

    // 连接、定时任务和会话状态由控制线程统一修改。
    private volatile ConnectionEvent status = new ConnectionEvent(0, State.DISCONNECTED, "");
    private WebSocketClientImpl current;
    private Future<?> discovery;
    private ScheduledFuture<?> authenticationRetry;
    private ScheduledFuture<?> retry;
    private String sessionId;
    private boolean forceIdentify;

    public BotGateway(EventBus events, AppConfig config) {
        this.events = events;
        this.config = config;
        this.control.setRemoveOnCancelPolicy(true);
        this.control.setExecuteExistingDelayedTasksAfterShutdownPolicy(false);
    }

    public void start() {
        this.submit(() -> {
            if (!this.stopping.get() && this.current == null && this.discovery == null && this.retry == null) {
                this.connect();
            }
        });
    }

    public State state() {
        return this.status.state();
    }

    public boolean requestReconnect() {
        ConnectionEvent requested = this.status;
        if (requested.state() != State.CONNECTED || this.stopping.get() || !this.requestingReconnect.compareAndSet(false, true)) {
            return false;
        }
        try {
            return !this.events.publish(new ReconnectRequestedEvent()).isCanceled() && this.submit(() -> {
                if (this.status == requested && this.current != null) {
                    this.disconnect(this.current, "手动重连");
                }
            });
        } finally {
            this.requestingReconnect.set(false);
        }
    }

    private void connect() {
        if (this.stopping.get()) {
            return;
        }
        log.debug("开始获取 QQ WebSocket 网关地址");
        this.discovery = this.connectionWorker.submit(() -> {
            try {
                URI url = URI.create(BotApiClient.getWebsocketUrl());
                this.submit(() -> this.open(url));
            } catch (Exception failure) {
                this.submit(() -> {
                    this.discovery = null;
                    log.warn("获取 QQ 网关地址失败 (#{})", this.status.connectionId(), failure);
                    this.scheduleReconnect(this.status.connectionId(),
                        "获取 QQ 网关地址失败（" + failure.getClass().getSimpleName() + "）");
                });
            }
        });
    }

    private void open(URI url) {
        this.discovery = null;
        if (this.stopping.get()) {
            return;
        }
        WebSocketClientImpl client = new WebSocketClientImpl(url, this.stopping::get,
            (source, message) -> this.submit(() -> this.receive(source, message)),
            (source, code) -> this.submit(() -> this.disconnect(source, "QQ 网关关闭码 " + code)));
        this.current = client;
        this.changeState(client.connectionId(), State.CONNECTING, "");
        this.resetHandshakeTimeout(client);
        try {
            log.debug("发起 QQ WebSocket 连接 (#{})", client.connectionId());
            client.connect();
        } catch (RuntimeException failure) {
            log.warn("QQ 网关无法建立连接 (#{})", client.connectionId(), failure);
            this.disconnect(client, "QQ 网关无法建立连接");
        }
    }

    private void resetHandshakeTimeout(WebSocketClientImpl client) {
        client.resetHandshakeTimeout(this.control, () -> this.disconnect(client, "QQ 网关登录超时"));
    }

    private void receive(WebSocketClientImpl ws, String text) {
        if (this.current != ws || this.stopping.get()) {
            return;
        }
        try {
            Opcode.Data opdata = CodecUtil.decode(Opcode.Data.CODEC, text).orThrow();
            log.debug("收到 QQ 网关包 (#{})，opdata={}", ws.connectionId(), opdata);
            if (opdata.sequence() > 0) {
                BotCache.SEQUENCE.accumulateAndGet(opdata.sequence(), Math::max);
            }

            switch (opdata.opcode()) {
                case DISPATCH -> this.receiveDispatch(ws, opdata);
                case HEARTBEAT -> this.send(ws, Opcode.of(Opcode.HEARTBEAT_ACK, JsonNull.INSTANCE));
                case RECONNECT -> this.disconnect(ws, "QQ 网关要求重连");
                case INVALID_SESSION -> this.invalidSession(ws);
                case HELLO -> this.handleHello(ws, opdata.decodeData(HelloPacket.class));
                case HEARTBEAT_ACK -> {
                    if (ws.heartbeat() != null) {
                        ws.heartbeat().acknowledge();
                    }
                }
                case IDENTIFY, RESUME -> log.debug("忽略服务端发来的 QQ 网关 opcode {}", opdata.opcode().code());
            }
        } catch (RuntimeException failure) {
            log.warn("处理 QQ 网关包失败 (#{})", ws.connectionId(), failure);
        }
    }

    private void handleHello(WebSocketClientImpl client, HelloPacket packet) {
        long interval = packet.heartbeatInterval();
        if (interval <= 0 || interval > Integer.MAX_VALUE) {
            log.warn("QQ 网关心跳间隔无效 (#{})，心跳间隔={} ms", client.connectionId(), interval);
            this.disconnect(client, "QQ 网关心跳间隔无效");
            return;
        }
        log.debug("收到 QQ 网关 Hello (#{})，心跳间隔={} 毫秒", client.connectionId(), interval);
        BotHeartBeat previous = client.heartbeat();
        if (previous != null) {
            previous.close();
        }
        BotHeartBeat heartbeat = new BotHeartBeat(this.control, interval,
            opdata -> this.send(client, opdata),
            () -> this.disconnect(client, "QQ 网关心跳未收到 ACK"));
        client.setHeartbeat(heartbeat);

        this.authenticate(client);
    }

    private void authenticate(WebSocketClientImpl client) {
        if (this.stopping.get() || this.current != client || !client.isOpen()) {
            return;
        }
        log.debug("准备获取 QQ 网关鉴权令牌 (#{})", client.connectionId());
        AppToken token;
        try {
            token = BotApiClient.getAccessToken();
        } catch (Exception failure) {
            if (!this.stopping.get() && client.isOpen()) {
                log.warn("获取 QQ 网关访问令牌失败 (#{})，{} ms 后重试",
                    client.connectionId(), TOKEN_RETRY_DELAY_MS, failure);
                this.authenticationRetry = this.control.schedule(() -> {
                    this.authenticationRetry = null;
                    this.authenticate(client);
                }, TOKEN_RETRY_DELAY_MS, TimeUnit.MILLISECONDS);
            }
            return;
        }
        if (this.stopping.get() || !client.isOpen()) {
            return;
        }
        long sequence = BotCache.SEQUENCE.get();
        if (!this.forceIdentify && !token.session().isBlank() && sequence != 0) {
            this.sessionId = token.session();
            client.setResuming(true);
            log.debug("尝试恢复 QQ 网关会话 (#{})，序号={}", client.connectionId(), sequence);
            SessionResumePacket packet = new SessionResumePacket(token.token(), this.sessionId, sequence);
            this.send(client, Opcode.of(Opcode.RESUME, packet));
        } else {
            this.identify(client, token);
        }
    }

    private void identify(WebSocketClientImpl client, AppToken token) {
        client.setResuming(false);
        this.sessionId = null;
        BotCache.SEQUENCE.set(0);
        LoginPacket packet = LoginPacket.minimize(token.token(), this.config.intentsMask());
        log.debug("尝试建立新的 QQ 网关会话 (#{})，订阅位掩码={}", client.connectionId(), packet.intents());
        this.send(client, Opcode.of(Opcode.IDENTIFY, packet));
    }

    private void invalidSession(WebSocketClientImpl client) {
        if (this.authenticationRetry != null || client.heartbeat() == null) {
            return;
        }
        log.debug("QQ 网关拒绝当前会话 (#{})，正在恢复会话={}", client.connectionId(), client.isResuming());
        if (client.isResuming()) {
            this.clearSession();
            if (client.isOpen()) {
                this.resetHandshakeTimeout(client);
                client.setResuming(false);
                this.authenticate(client);
                return;
            }
        } else {
            this.clearSession();
        }
        this.disconnect(client, "QQ 网关拒绝当前会话");
    }

    private void receiveDispatch(WebSocketClientImpl client, Opcode.Data opdata) {
        if (this.authenticationRetry != null || client.heartbeat() == null) {
            log.debug("忽略 QQ 网关事件 (#{})，事件={}，等待令牌重试={}，已配置心跳={}",
                client.connectionId(), opdata.type(), this.authenticationRetry != null, client.heartbeat() != null);
            return;
        }
        OpEvent.Data<?> data = opdata.eventData();
        switch (data.event()) {
            case NONE -> {
                return;
            }
            case READY -> {
                if (client.isAuthenticated() || client.isResuming()) {
                    return;
                }

                if (!(data.data() instanceof ReadyPacket ready) || ready.session().isBlank()) {
                    this.disconnect(client, "QQ 网关 READY 载荷或会话 ID 无效");
                    return;
                }
                String session = ready.session();
                try {
                    BotApiClient.updateSession(session);
                } catch (Exception failure) {
                    log.warn("保存 QQ 网关会话失败 (#{})", client.connectionId(), failure);
                    this.disconnect(client, "保存 QQ 网关会话失败（" + failure.getClass().getSimpleName() + "）");
                    return;
                }
                this.sessionId = session;
                this.authenticated(client);
            }
            case RESUMED -> {
                if (!client.isResuming()) {
                    return;
                }
                this.authenticated(client);
            }
            default -> {
                if (!client.isAuthenticated() && !client.isResuming()) {
                    return;
                }
            }
        }

        this.dispatch(new BotDispatchEvent<>(client.connectionId(), data, opdata.sequence()));
    }

    private void authenticated(WebSocketClientImpl client) {
        client.markAuthenticated();
        this.forceIdentify = false;
        client.heartbeat().start();
        this.changeState(client.connectionId(), State.CONNECTED, "");
        log.info("QQ 网关已登录 (#{})", client.connectionId());
    }

    private boolean send(WebSocketClientImpl client, Opcode.Data data) {
        try {
            String payload = CodecUtil.encode(Opcode.Data.CODEC, data).orThrow();
            client.send(payload);
            log.debug("QQ 网关包已加入发送队列 (#{})，opcode={}", client.connectionId(), data.opcode());
            return true;
        } catch (RuntimeException failure) {
            log.warn("QQ 网关发送失败 (#{})，opcode={}", client.connectionId(), data.opcode().code(), failure);
            return false;
        }
    }

    private void clearSession() {
        this.forceIdentify = true;
        this.sessionId = null;
        try {
            BotApiClient.clearSession();
        } catch (Exception failure) {
            log.warn("清除 QQ 网关会话失败 (#{})", this.status.connectionId(), failure);
        } finally {
            BotCache.SEQUENCE.set(0);
        }
    }

    private void persistSequence() {
        if (this.sessionId == null || this.sessionId.isBlank()) {
            log.debug("跳过 QQ 网关事件序号保存 (#{})，当前无会话", this.status.connectionId());
            return;
        }
        try {
            BotApiClient.saveSequence(this.sessionId);
        } catch (Exception failure) {
            log.warn("保存 QQ 网关事件序号失败 (#{})", this.status.connectionId(), failure);
        }
    }

    private void disconnect(WebSocketClientImpl client, String reason) {
        if (client != this.current) {
            return;
        }
        log.debug("关闭 QQ WebSocket 连接 (#{})，原因={}", client.connectionId(), reason);
        this.current = null;
        if (this.authenticationRetry != null) {
            this.authenticationRetry.cancel(false);
            this.authenticationRetry = null;
        }
        client.abort();
        if (client.isResuming() && !this.stopping.get() && !this.forceIdentify) {
            this.clearSession();
        } else {
            this.persistSequence();
        }
        this.scheduleReconnect(client.connectionId(), reason);
    }

    private void scheduleReconnect(long connectionId, String reason) {
        if (!this.stopping.get()) {
            log.warn("QQ 网关 (#{})，{}，{} ms 后重连", connectionId, reason, RECONNECT_DELAY_MS);
            this.changeState(connectionId, State.DISCONNECTED, reason);
            this.retry = this.control.schedule(() -> {
                this.retry = null;
                this.connect();
            }, RECONNECT_DELAY_MS, TimeUnit.MILLISECONDS);
        }
    }

    private void changeState(long connectionId, State state, String reason) {
        log.debug("QQ 网关状态变更 (#{})，原状态={}，新状态={}", connectionId, this.status.state(), state);
        this.status = new ConnectionEvent(connectionId, state, reason);
        this.dispatch(this.status);
    }

    private void dispatch(Event event) {
        this.dispatcher.execute(() -> this.events.publish(event));
    }

    private boolean submit(Runnable task) {
        if (this.stopping.get()) {
            return false;
        }
        try {
            this.control.execute(task);
            return true;
        } catch (RejectedExecutionException ignored) {
            return false;
        }
    }

    @Override
    public void close() {
        if (this.stopping.compareAndSet(false, true)) {
            this.control.execute(() -> {
                try {
                    if (this.discovery != null) {
                        this.discovery.cancel(true);
                        this.discovery = null;
                    }
                    if (this.retry != null) {
                        this.retry.cancel(false);
                    }
                    if (this.current != null) {
                        this.disconnect(this.current, "QQ 网关已停止");
                    } else {
                        this.persistSequence();
                    }
                    this.changeState(this.status.connectionId(), State.STOPPED, "");
                } finally {
                    this.connectionWorker.shutdownNow();
                    this.dispatcher.shutdown();
                    this.control.shutdown();
                    this.stopped.complete(null);
                }
            });
        }
        this.stopped.join();
    }
}
