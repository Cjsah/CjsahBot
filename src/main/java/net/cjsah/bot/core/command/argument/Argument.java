package net.cjsah.bot.core.command.argument;

import net.cjsah.bot.core.command.StringReader;
import net.cjsah.bot.core.exception.CommandException;

public interface Argument<T> {

    T parse(final StringReader node) throws CommandException;
}
