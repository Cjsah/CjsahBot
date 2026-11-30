package net.cjsah.bot.core.command.builder;

import lombok.AccessLevel;
import lombok.Getter;
import net.cjsah.bot.core.command.Commands;
import net.cjsah.bot.core.command.execute.Command;
import net.cjsah.bot.core.command.source.CommandSource;
import net.cjsah.bot.core.command.tree.CommandNode;
import net.cjsah.bot.core.command.tree.RootCommandNode;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

@Getter
public abstract class ArgumentBuilder<T extends ArgumentBuilder<T>> {
    @Getter(AccessLevel.NONE)
    private final RootCommandNode arguments = new RootCommandNode();
    private Predicate<CommandSource<?>> requirement = Commands.passRequirement();
    private final Set<String> pluginIds = new HashSet<>();
    private Command command;
    private String description;

    protected abstract T getThis();

    public abstract CommandNode build();

    public T then(final ArgumentBuilder<?> argument) {
        this.arguments.addChild(argument.build());
        return getThis();
    }

    public T then(final CommandNode argument) {
        this.arguments.addChild(argument);
        return getThis();
    }

    public Collection<CommandNode> getArguments() {
        return this.arguments.getChildren();
    }

    public T executes(final Command command) {
        this.command = command;
        return getThis();
    }

    public T requires(final Predicate<CommandSource<?>> requirement) {
        this.requirement = requirement;
        return getThis();
    }

    public T description(String description) {
        this.description = description;
        return getThis();
    }

    public T byPlugin(String pluginId) {
        if (pluginId != null) {
            this.pluginIds.add(pluginId);
        }
        return getThis();
    }

    public T byPlugins(Collection<String> pluginIds) {
        this.pluginIds.addAll(pluginIds);
        return getThis();
    }

    public boolean containsPlugin(String pluginId) {
        return this.pluginIds.contains(pluginId);
    }
}
