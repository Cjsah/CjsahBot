package net.cjsah.bot.core.exception;

public class CommandExceptionFactory extends CustomExceptionFactory<CommandException> {
    public CommandExceptionFactory(String message) {
        super(message, CommandException::new);
    }
}
