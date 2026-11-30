package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.util.CodecUtil;

@RequiredArgsConstructor
public enum InteractionCode {
    SUCCESS(0),
    FAILURE(1),
    TOO_FREQUENT(2),
    DUPLICATE(3),
    NO_PERMISSION(4),
    ADMIN_ONLY(5),
    ;

    public static final Codec<InteractionCode> CODEC = CodecUtil.fromEnumValue(InteractionCode.class, it -> it.code, Codec.INT);

    private final int code;
}
