package net.cjsah.bot.core.command.source;

import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.data.MemberRole;
import net.cjsah.bot.core.data.req.MessageBuilder;
import net.cjsah.bot.core.data.res.MessageResponse;
import org.jspecify.annotations.Nullable;

@Slf4j
public final class ConsoleCommandSource extends CommandSource<ConsoleCommandSource.ConsoleCommandSender> {

    public ConsoleCommandSource() {
        super(new ConsoleCommandSender());
    }

    @Override
    public @Nullable MessageResponse sendFeedback(MessageBuilder message) {
        for (String line : message.toString().split("\n")) {
            log.info(line);
        }
        return null;
    }

    @Override
    public boolean isGroup() {
        return false;
    }

    @Override
    public boolean isConsole() {
        return true;
    }

    static class ConsoleCommandSender implements CommandSender {
        @Override
        public String getUserId() {
            return "console";
        }

        @Override
        public MemberRole role() {
            return MemberRole.OWNER;
        }
    }

}
