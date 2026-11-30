package net.cjsah.bot.core.command;

import net.cjsah.bot.core.command.context.CommandContextBuilder;
import net.cjsah.bot.core.command.tree.CommandNode;
import net.cjsah.bot.core.exception.CommandException;

import java.util.Collections;
import java.util.Map;

public record ParseResults(CommandContextBuilder context, StringReader reader, Map<CommandNode, CommandException> exceptions) {
    public ParseResults(final CommandContextBuilder context) {
        this(context, new StringReader(""), Collections.emptyMap());
    }
}

