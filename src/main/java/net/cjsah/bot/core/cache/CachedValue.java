package net.cjsah.bot.core.cache;

import lombok.extern.slf4j.Slf4j;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** A cache for one non-null value, with periodic expiration checks and on-demand refresh. */
@Slf4j
public final class CachedValue<T> implements AutoCloseable {
    private final Supplier<? extends T> updater;
    private final boolean returnImmediately;
    private final long expireNanos;
    private final ScheduledExecutorService executor;
    private final Object monitor = new Object();
    private T value;
    private long refreshedAt;
    private CompletableFuture<T> inFlight;
    private Thread refreshThread;

    /**
     * Starts empty and expired. Both intervals are positive and measured in seconds.
     * The cache checks for expiration every {@code refreshSeconds} seconds and expires
     * {@code expireSeconds} seconds after the last successful refresh.
     */
    public CachedValue(Supplier<? extends T> updater, boolean returnImmediately, int refreshSeconds, int expireSeconds) {
        if (refreshSeconds <= 0 || expireSeconds <= 0) {
            throw new IllegalArgumentException("Refresh and expiration intervals must be positive");
        }

        this.updater = Objects.requireNonNull(updater);
        this.returnImmediately = returnImmediately;
        this.expireNanos = TimeUnit.SECONDS.toNanos(expireSeconds);
        this.executor = Executors.newSingleThreadScheduledExecutor(
            Thread.ofVirtual().name("cached-value-refresh").inheritInheritableThreadLocals(false).factory()
        );
        this.executor.scheduleWithFixedDelay(this::checkExpiration, refreshSeconds, refreshSeconds, TimeUnit.SECONDS);
    }

    /**
     * Starts a background refresh when expired, or joins one already in progress. If immediate
     * reads are enabled and a value has been loaded, returns that value without waiting.
     * Otherwise, waits for the refresh result and propagates its failure if it fails.
     */
    public T get() {
        CompletableFuture<T> refresh;
        synchronized (this.monitor) {
            T current = this.value;
            refresh = this.refreshIfExpired();
            if (current != null && (refresh == null || this.returnImmediately)) {
                return current;
            }
            if (refresh == null) {
                throw new IllegalStateException("Cache was closed before a value was loaded");
            }
            if (Thread.currentThread() == this.refreshThread) {
                throw new IllegalStateException("The cache updater cannot wait for its own refresh");
            }
        }
        return refresh.join();
    }

    /** Stops future refreshes without interrupting work already submitted or discarding the cached value. */
    @Override
    public void close() {
        synchronized (this.monitor) {
            this.executor.shutdown();
        }
    }

    private void checkExpiration() {
        synchronized (this.monitor) {
            this.refreshIfExpired();
        }
    }

    // Called with the monitor held so readers and the scheduled check share one refresh.
    private CompletableFuture<T> refreshIfExpired() {
        if (this.inFlight == null && !this.executor.isShutdown()
            && (this.value == null || System.nanoTime() - this.refreshedAt >= this.expireNanos)) {
            this.inFlight = CompletableFuture.supplyAsync(this::load, this.executor);
        }
        return this.inFlight;
    }

    private T load() {
        synchronized (this.monitor) {
            this.refreshThread = Thread.currentThread();
        }
        T updated = null;
        try {
            updated = Objects.requireNonNull(this.updater.get(), "Cache updater returned null");
            return updated;
        } catch (RuntimeException failure) {
            log.warn("Cache refresh failed ({})", failure.getClass().getName());
            throw failure;
        } finally {
            synchronized (this.monitor) {
                if (updated != null) {
                    this.value = updated;
                    this.refreshedAt = System.nanoTime();
                }
                this.refreshThread = null;
                this.inFlight = null;
            }
        }
    }
}
