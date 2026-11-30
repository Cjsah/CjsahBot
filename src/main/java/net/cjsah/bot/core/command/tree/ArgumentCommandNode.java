package net.cjsah.bot.core.command.tree;

import lombok.Getter;
import net.cjsah.bot.core.command.StringReader;
import net.cjsah.bot.core.command.argument.Argument;
import net.cjsah.bot.core.command.builder.ArgumentBuilder;
import net.cjsah.bot.core.command.builder.RequiredArgumentBuilder;
import net.cjsah.bot.core.command.context.CommandContextBuilder;
import net.cjsah.bot.core.command.context.ParsedArgument;
import net.cjsah.bot.core.command.execute.Command;
import net.cjsah.bot.core.command.source.CommandSource;
import net.cjsah.bot.core.exception.CommandException;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.function.Predicate;

@Getter
public class ArgumentCommandNode<T> extends CommandNode {
    private final String name;
    private final Argument<T> argument;

    public ArgumentCommandNode(String name, Argument<T> argument, Collection<String> pluginIds, @Nullable Command command, Predicate<CommandSource<?>> requirement, String description) {
        super(pluginIds, command, requirement, description);
        this.name = name;
        this.argument = argument;
    }

    @Override
    public String getName() {
        return this.name;
    }

    @Override
    public String getUsageText() {
        return "<" + this.name + ">";
    }

    @Override
    protected boolean isValidInput(String input) {
        try {
            final StringReader reader = new StringReader(input);
            this.argument.parse(reader);
            return !reader.canRead() || reader.peek() == ' ';
        } catch (final CommandException ignored) {
            return false;
        }
    }

    @Override
    public void parse(StringReader reader, CommandContextBuilder contextBuilder) throws CommandException {
        final int start = reader.getCursor();
        final T result = this.argument.parse(reader);
        final ParsedArgument<T> parsed = new ParsedArgument<>(start, reader.getCursor(), result);

        contextBuilder.withArgument(this.name, parsed);
        contextBuilder.withNode(this, parsed.getRange());

    }

    @Override
    protected ArgumentBuilder<?> builderFactory() {
        RequiredArgumentBuilder<T> builder = RequiredArgumentBuilder.argument(null, this.name, this.argument);
        builder.byPlugins(this.getPluginIds());
        builder.description(this.getDescription());
        return builder;
    }

    @Override
    public boolean equals(final Object o) {
        if (this == o) return true;
        if (!(o instanceof ArgumentCommandNode<?> that)) return false;

        if (!this.name.equals(that.name)) return false;
        if (!this.argument.equals(that.argument)) return false;
        return super.equals(o);
    }

    @Override
    public int hashCode() {
        int result = name.hashCode();
        result = 31 * result + this.argument.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "<argument " + this.name + ":" + this.argument + ">";
    }
}
