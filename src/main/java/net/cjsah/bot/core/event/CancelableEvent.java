package net.cjsah.bot.core.event;

import java.util.concurrent.atomic.AtomicBoolean;

public abstract class CancelableEvent implements Event {
    private final AtomicBoolean canceled = new AtomicBoolean();

    public final void cancel() {
        this.canceled.set(true);
    }

    public final boolean isCanceled() {
        return this.canceled.get();
    }
}
