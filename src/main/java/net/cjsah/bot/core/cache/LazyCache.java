package net.cjsah.bot.core.cache;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

/** A lazily initialized cache for a single non-null value. */
public final class LazyCache<T> {
    private final Supplier<? extends T> initializer;
    private final boolean returnImmediately;
    private final Object monitor = new Object();
    private volatile T value;

    public LazyCache(Supplier<? extends T> initializer, boolean returnImmediately) {
        this.initializer = Objects.requireNonNull(initializer);
        this.returnImmediately = returnImmediately;
    }

    /**
     * Waits for the first value to be initialized, retrying on the next access if initialization fails.
     * With immediate reads enabled, returns the last published value while an update is in progress.
     * Otherwise waits for the update to finish.
     */
    public T get() {
        T current = this.value;
        if (this.returnImmediately && current != null) {
            return current;
        }

        synchronized (this.monitor) {
            if (this.value == null) {
                this.value = Objects.requireNonNull(this.initializer.get());
            }
            return this.value;
        }
    }

    /** Publishes a value, including before the first call to get(). */
    public void set(T value) {
        synchronized (this.monitor) {
            this.value = Objects.requireNonNull(value);
        }
    }

    /** Runs an exclusive operation with the current value and allows the action to publish a replacement via set(). */
    public <R> R withValue(Function<? super T, ? extends R> action) {
        synchronized (this.monitor) {
            return action.apply(this.get());
        }
    }
}
