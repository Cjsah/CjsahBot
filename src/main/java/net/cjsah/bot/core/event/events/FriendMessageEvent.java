package net.cjsah.bot.core.event.events;

import net.cjsah.bot.core.data.Message;

public record FriendMessageEvent(long connectionId, long sequence, Message message) implements MessageEvent {
}
