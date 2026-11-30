package net.cjsah.bot.core.plugin.registry;

import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.command.CommandDispatcher;
import net.cjsah.bot.core.command.Commands;
import net.cjsah.bot.core.command.argument.Argument;
import net.cjsah.bot.core.command.builder.LiteralArgumentBuilder;
import net.cjsah.bot.core.command.builder.RequiredArgumentBuilder;
import net.cjsah.bot.core.command.simple.SimpleCommand;
import net.cjsah.bot.core.command.simple.SimpleCommandParser;
import net.cjsah.bot.core.exception.CommandException;
import net.cjsah.bot.core.plugin.PluginMetadata;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.function.Function;

@RequiredArgsConstructor
public final class PluginCommandRegistry implements AutoCloseable {
    private final CommandDispatcher dispatcher;
    private final PluginMetadata pluginInfo;
    private boolean closed;

    public LiteralArgumentBuilder literal(String string) {
        return LiteralArgumentBuilder.literal(this.pluginInfo.id(), string);
    }

    public <T> RequiredArgumentBuilder<T> argument(String string, Argument<T> argument) {
        return RequiredArgumentBuilder.argument(this.pluginInfo.id(), string, argument);
    }

    public LiteralArgumentBuilder register(LiteralArgumentBuilder literal) {
        synchronized (this.dispatcher) {
            if (this.closed) {
                throw new IllegalStateException("插件已卸载: " + this.pluginInfo.id());
            }
            this.dispatcher.register(literal);
            return literal;
        }
    }

    public LiteralArgumentBuilder register(Function<PluginCommandRegistry, LiteralArgumentBuilder> factory) {
        synchronized (this.dispatcher) {
            if (this.closed) {
                throw new IllegalStateException("插件已卸载: " + this.pluginInfo.id());
            }
            LiteralArgumentBuilder literal = factory.apply(this);
            this.dispatcher.register(literal);
            return literal;
        }
    }

    public int register(Class<?> clazz) {
        int counter = 0;
        for (Method method : clazz.getDeclaredMethods()) {
            if (this.register(method, true)) {
                counter++;
            }
        }
        Commands.log.debug("{} registered {} commands", this.pluginInfo.id(), counter);
        return counter;
    }

    public boolean register(Method method) {
        return register(method, false);
    }

    public boolean register(Method method, boolean ignoreValidErr) {
        if (!isValidMethod(method)) {
            if (ignoreValidErr) return false;
            throw new UnsupportedOperationException("The command method not a valid method!");
        }
        SimpleCommand annotation = method.getDeclaredAnnotation(SimpleCommand.class);
        String cmd = annotation.value();
        String desc = annotation.description();
//        UserRole permission = annotation.permission();
        SimpleCommandParser parser = new SimpleCommandParser(this, cmd);
        try {
            LiteralArgumentBuilder root = parser.parse(method, desc);
//            root.requires(source -> source.hasPermission(permission, root.getPluginIds()));
            this.dispatcher.register(root);
            return true;
        } catch (CommandException e) {
            Commands.log.warn("Failed to parse simple command", e);
            return false;
        }
    }

    @Override
    public void close() {
        synchronized (this.dispatcher) {
            if (!this.closed) {
                this.closed = true;
                this.dispatcher.deregisterPlugin(this.pluginInfo.id());
            }
        }
    }

    public boolean isValidMethod(Method method) {
        return Modifier.isPublic(method.getModifiers()) &&
            Modifier.isStatic(method.getModifiers()) &&
            !method.isBridge() &&
            method.isAnnotationPresent(SimpleCommand.class);
    }

}
