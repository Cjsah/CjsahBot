package net.cjsah.bot.core.event.events;

import net.cjsah.bot.core.command.source.CommandSender;
import net.cjsah.bot.core.data.Message;
import net.cjsah.bot.core.event.Event;

public sealed interface MessageEvent extends Event, CommandSender permits FriendMessageEvent, GroupMessageEvent {
    long connectionId();

    long sequence();

    Message message();

    @Override
    default String getUserId() {
        return this.message().sender().id();
    }
}
