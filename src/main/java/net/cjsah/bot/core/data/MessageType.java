package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.util.CodecUtil;

@RequiredArgsConstructor
public enum MessageType {
    NORMAL(0),
    CARD(3),
    PARALLEL(101),
    MESSAGE_GROUP(102),
    QUOTE(103),
    ;

    public static final Codec<MessageType> CODEC = CodecUtil.fromEnumValue(MessageType.class, it -> it.code, Codec.INT);

    private final int code;
}
