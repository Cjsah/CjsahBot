package net.cjsah.bot.core.connection;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.framing.CloseFrame;
import org.java_websocket.handshake.ServerHandshake;

import java.io.IOException;
import java.net.URI;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.ObjIntConsumer;

@Slf4j
public final class WebSocketClientImpl extends WebSocketClient {
    private static final AtomicLong ID_CACHE = new AtomicLong(0);

    private final long id = ID_CACHE.incrementAndGet();
    private final BooleanSupplier stopping;
    private final BiConsumer<WebSocketClientImpl, String> messageHandler;
    private final ObjIntConsumer<WebSocketClientImpl> closeHandler;

    // 网关控制线程管理这条连接的认证状态和定时任务。
    @Setter
    @Getter
    private boolean resuming;
    @Getter
    private boolean authenticated;
    private ScheduledFuture<?> handshakeDeadline;
    @Setter
    private BotHeartBeat heartbeat;

    public WebSocketClientImpl(
        URI url,
        BooleanSupplier stopping,
        BiConsumer<WebSocketClientImpl, String> messageHandler,
        ObjIntConsumer<WebSocketClientImpl> closeHandler
    ) {
        super(url);
        this.stopping = stopping;
        this.messageHandler = messageHandler;
        this.closeHandler = closeHandler;
        this.setConnectionLostTimeout(0);
        this.setDaemon(true);
    }

    public long connectionId() {
        return this.id;
    }

    public void markAuthenticated() {
        this.resuming = false;
        this.authenticated = true;
        this.cancelHandshakeTimeout();
    }

    public BotHeartBeat heartbeat() {
        return this.heartbeat;
    }

    public void resetHandshakeTimeout(ScheduledExecutorService scheduler, Runnable onTimeout) {
        this.cancelHandshakeTimeout();
        this.handshakeDeadline = scheduler.schedule(onTimeout, 15_000, TimeUnit.MILLISECONDS);
    }

    private void cancelHandshakeTimeout() {
        ScheduledFuture<?> deadline = this.handshakeDeadline;
        if (deadline != null) {
            deadline.cancel(false);
            this.handshakeDeadline = null;
        }
    }

    @Override
    public void onOpen(ServerHandshake handshake) {
        log.debug("QQ WebSocket 握手完成 (#{})", this.id);
        if (this.stopping.getAsBoolean()) {
            this.abort();
        }
    }

    @Override
    public void onMessage(String message) {
        this.messageHandler.accept(this, message);
    }

    @Override
    public void onClose(int code, String reason, boolean remote) {
        log.debug("QQ WebSocket 已关闭 (#{})，关闭码={}，由对端触发={}，原因={}", this.id, code, remote, reason);
        this.closeHandler.accept(this, code);
    }

    @Override
    public void onError(Exception failure) {
        log.warn("QQ WebSocket 发生异常 (#{})", this.id, failure);
    }

    public void abort() {
        if (this.heartbeat != null) {
            this.heartbeat.close();
        }
        this.cancelHandshakeTimeout();
        try {
            this.closeConnection(CloseFrame.ABNORMAL_CLOSE, "Connection reset");
        } catch (RuntimeException failure) {
            log.warn("关闭 QQ 网关连接失败 (#{})", this.id, failure);
        } finally {
            var socket = this.getSocket();
            if (socket != null) {
                try {
                    socket.close();
                } catch (IOException failure) {
                    log.warn("关闭 QQ 网关套接字失败 (#{})", this.id, failure);
                }
            }
        }
    }

    public enum Status {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        ;

        public boolean isConnected() {
            return this == CONNECTED;
        }
    }
}
