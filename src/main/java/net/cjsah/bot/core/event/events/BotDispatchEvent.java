package net.cjsah.bot.core.event.events;

import net.cjsah.bot.core.event.Event;
import net.cjsah.bot.core.qq.OpEvent;

/** QQ 网关下发的分发事件，序号缺失时为 {@code 0}。 */
public record BotDispatchEvent<T>(long connectionId, OpEvent.Data<T> data, long sequence) implements Event {
}
