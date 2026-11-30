package net.cjsah.bot.core.command.argument.more;

import net.cjsah.bot.core.command.StringReader;
import net.cjsah.bot.core.command.argument.Argument;
import net.cjsah.bot.core.command.context.CommandContext;
import net.cjsah.bot.core.exception.BuiltinExceptions;
import net.cjsah.bot.core.exception.CommandException;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AtArgument implements Argument<String> {
    public static final Pattern MENTION = Pattern.compile("<@([A-Za-z0-9_-]+)>");

    public static AtArgument atArg() {
        return new AtArgument();
    }

    public static Optional<String> get(CommandContext context, String name) {
        return context.getArgument(name, String.class);
    }

    @Override
    public String parse(final StringReader reader) throws CommandException {
        reader.skipWhitespace();
        Matcher mention = MENTION.matcher(reader.getRemaining());
        if (!mention.lookingAt() || "all".equalsIgnoreCase(mention.group(1))) {
            throw BuiltinExceptions.COMMAND_PATTERN_ERROR.create("请 @ 一位群成员");
        }
        reader.setCursor(reader.getCursor() + mention.end());
        return mention.group(1);
    }
}
