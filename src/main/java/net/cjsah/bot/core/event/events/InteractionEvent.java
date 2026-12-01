package net.cjsah.bot.core.event.events;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.experimental.Accessors;
import net.cjsah.bot.core.data.Interaction;
import net.cjsah.bot.core.data.InteractionCode;
import net.cjsah.bot.core.event.Event;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

@Getter
@Accessors(fluent = true)
public final class InteractionEvent implements Event {
    private final long connectionId;
    private final long sequence;
    private final Interaction interaction;
    private final Interaction.Type type;
    @Getter(AccessLevel.NONE)
    private final AtomicReference<InteractionCode> response = new AtomicReference<>();

    public InteractionEvent(long connectionId, long sequence, Interaction interaction) {
        this.connectionId = connectionId;
        this.sequence = sequence;
        this.interaction = Objects.requireNonNull(interaction);
        this.type = this.interaction.type();
    }

    /** 第一个提交的结果生效。 */
    public boolean respond(InteractionCode code) {
        return this.response.compareAndSet(null, Objects.requireNonNull(code));
    }

    /** 没有监听器提交结果时返回失败。 */
    public InteractionCode response() {
        return Objects.requireNonNullElse(this.response.get(), InteractionCode.FAILURE);
    }
}
