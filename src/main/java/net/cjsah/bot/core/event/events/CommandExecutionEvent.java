package net.cjsah.bot.core.event.events;

import net.cjsah.bot.core.command.context.CommandContext;
import net.cjsah.bot.core.event.CancelableEvent;

import java.util.Objects;

/** 命令解析成功后、执行回调之前发布。 */
public final class CommandExecutionEvent extends CancelableEvent {
    private final CommandContext context;

    public CommandExecutionEvent(CommandContext context) {
        this.context = Objects.requireNonNull(context);
    }

    public CommandContext context() {
        return this.context;
    }
}
