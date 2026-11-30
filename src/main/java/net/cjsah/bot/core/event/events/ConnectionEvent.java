package net.cjsah.bot.core.event.events;

import net.cjsah.bot.core.event.Event;

public record ConnectionEvent(long connectionId, State state, String reason) implements Event {
    public enum State {
        DISCONNECTED, CONNECTING, CONNECTED, STOPPED
    }
}
