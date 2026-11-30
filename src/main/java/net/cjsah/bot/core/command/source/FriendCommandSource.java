package net.cjsah.bot.core.command.source;

import net.cjsah.bot.core.api.BotApiClient;
import net.cjsah.bot.core.data.req.MessageBuilder;
import net.cjsah.bot.core.event.events.FriendMessageEvent;

public final class FriendCommandSource extends CommandSource<FriendMessageEvent> {
    public FriendCommandSource(FriendMessageEvent sender) {
        super(sender);
    }

    @Override
    public void sendFeedback(MessageBuilder message) {
        message.reply(this.sender.message().id());
        BotApiClient.sendFriendMessage(this.sender.getUserId(), message);
    }

    @Override
    public boolean isGroup() {
        return false;
    }

    @Override
    public boolean isConsole() {
        return false;
    }
}
