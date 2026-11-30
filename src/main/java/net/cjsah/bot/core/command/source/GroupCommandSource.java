package net.cjsah.bot.core.command.source;

import net.cjsah.bot.core.api.BotApiClient;
import net.cjsah.bot.core.data.req.MessageBuilder;
import net.cjsah.bot.core.event.events.GroupMessageEvent;

public final class GroupCommandSource extends CommandSource<GroupMessageEvent> {
    public GroupCommandSource(GroupMessageEvent sender) {
        super(sender);
    }

    @Override
    public void sendFeedback(MessageBuilder message) {
        message.reply(this.sender.message().id());
        BotApiClient.sendGroupMessage(this.sender.message().groupId(), message);
    }

    @Override
    public boolean isGroup() {
        return true;
    }

    @Override
    public boolean isConsole() {
        return false;
    }
}
