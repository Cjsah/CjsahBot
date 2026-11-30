package net.cjsah.bot.core.event.events;

import net.cjsah.bot.core.data.MemberRole;
import net.cjsah.bot.core.data.Message;

public record GroupMessageEvent(long connectionId, long sequence, Message message) implements MessageEvent {
    public String groupId() {
        return this.message.groupId();
    }

    @Override
    public boolean isGroup() {
        return true;
    }

    @Override
    public MemberRole role() {
        return this.message.sender().role();
    }
}
