package net.cjsah.bot.core.command.execute;

import net.cjsah.bot.core.command.context.CommandContext;
import net.cjsah.bot.core.exception.CommandException;

public interface Command {

    int run(CommandContext context) throws CommandException;
}
