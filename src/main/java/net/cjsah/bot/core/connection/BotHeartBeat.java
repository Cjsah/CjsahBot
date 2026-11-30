package net.cjsah.bot.core.connection;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonPrimitive;
import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.cache.BotCache;
import net.cjsah.bot.core.qq.Opcode;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

/** 在网关控制线程上发送心跳并追踪服务端的确认。 */
@Slf4j
public final class BotHeartBeat implements AutoCloseable {
    private final ScheduledExecutorService scheduler;
    private final long intervalMillis;
    private final Predicate<Opcode.Data> sender;
    private final Runnable onTimeout;
    private ScheduledFuture<?> task;
    private boolean awaitingAck;

    public BotHeartBeat(ScheduledExecutorService scheduler, long intervalMillis, Predicate<Opcode.Data> sender, Runnable onTimeout) {
        this.scheduler = scheduler;
        this.intervalMillis = intervalMillis;
        this.sender = sender;
        this.onTimeout = onTimeout;
    }

    public void start() {
        if (this.task != null) {
            return;
        }
        this.task = this.scheduler.scheduleWithFixedDelay(
            this::tick,
            this.intervalMillis,
            this.intervalMillis,
            TimeUnit.MILLISECONDS
        );
        log.debug("QQ 网关心跳任务已启动，间隔={} 毫秒", this.intervalMillis);
    }


    public void acknowledge() {
        this.awaitingAck = false;
    }

    private void tick() {
        if (this.awaitingAck) {
            this.onTimeout.run();
        } else {
            long sequence = BotCache.SEQUENCE.get();
            JsonElement payload = sequence == 0 ? JsonNull.INSTANCE : new JsonPrimitive(sequence);
            this.awaitingAck = this.sender.test(Opcode.of(Opcode.HEARTBEAT, payload));
        }
    }

    @Override
    public void close() {
        if (this.task != null && this.task.cancel(false)) {
            log.debug("QQ 网关心跳任务已取消");
        }
    }
}
