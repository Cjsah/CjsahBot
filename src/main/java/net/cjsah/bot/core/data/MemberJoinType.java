package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.util.CodecUtil;

@RequiredArgsConstructor
public enum MemberJoinType {
    APPLY("self_apply"),
    INVITE("invited"),
    ;

    public static final Codec<MemberJoinType> CODEC = CodecUtil.fromEnumStr(MemberJoinType.class, it -> it.scope);

    private final String scope;
}
