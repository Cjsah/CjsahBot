package net.cjsah.bot.core.command.source;

import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.data.req.MessageBuilder;

@Slf4j
public final class ConsoleCommandSource extends CommandSource<ConsoleCommandSource.ConsoleCommandSender> {

    public ConsoleCommandSource() {
        super(new ConsoleCommandSender());
    }

    @Override
    public boolean isGroup() {
        return false;
    }

    @Override
    public boolean isConsole() {
        return true;
    }

    @Override
    public void sendFeedback(MessageBuilder message) {
        for (String line : message.toString().split("\n")) {
            log.info(line);
        }
    }

    static class ConsoleCommandSender implements CommandSender {

        @Override
        public String getUserId() {
            return "console";
        }
    }

}
