package net.cjsah.bot.core.command.builder;

import lombok.Getter;
import net.cjsah.bot.core.command.argument.Argument;
import net.cjsah.bot.core.command.tree.ArgumentCommandNode;
import net.cjsah.bot.core.command.tree.CommandNode;
import org.jetbrains.annotations.Nullable;

@Getter
public class RequiredArgumentBuilder<T> extends ArgumentBuilder<RequiredArgumentBuilder<T>> {
    private final String name;
    private final Argument<T> argument;

    private RequiredArgumentBuilder(@Nullable final String pluginId, final String name, final Argument<T> argument) {
        this.name = name;
        this.argument = argument;
        this.byPlugin(pluginId);
    }

    public static <T> RequiredArgumentBuilder<T> argument(final String pluginId, final String name, final Argument<T> argument) {
        return new RequiredArgumentBuilder<>(pluginId, name, argument);
    }

    @Override
    protected RequiredArgumentBuilder<T> getThis() {
        return this;
    }

    @Override
    public ArgumentCommandNode<T> build() {
        final ArgumentCommandNode<T> result = new ArgumentCommandNode<>(
            this.getName(),
            this.getArgument(),
            this.getPluginIds(),
            this.getCommand(),
            this.getRequirement(),
            this.getDescription()
        );

        for (final CommandNode argument : this.getArguments()) {
            result.addChild(argument);
        }

        return result;
    }
}
