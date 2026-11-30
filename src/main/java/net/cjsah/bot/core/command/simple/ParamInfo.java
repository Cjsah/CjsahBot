package net.cjsah.bot.core.command.simple;

import net.cjsah.bot.core.command.context.CommandContext;

import java.util.function.Function;

public record ParamInfo (Class<?> type, Function<CommandContext, Object> factory) {
    public static Function<CommandContext, Object> arg(String name, Class<?> type) {
        return context -> context.getArgument(name, type).orElse(null);
    }

    public static Function<CommandContext, Object> self() {
        return context -> context;
    }

    public static Function<CommandContext, Object> source() {
        return CommandContext::getSource;
    }

    public static Function<CommandContext, Object> empty() {
        return context -> null;
    }
}
