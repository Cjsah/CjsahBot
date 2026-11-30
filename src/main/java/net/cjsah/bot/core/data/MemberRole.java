package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.util.CodecUtil;

@RequiredArgsConstructor
public enum MemberRole {
    NONE("none"),
    OWNER("owner"),
    ADMIN("admin"),
    MEMBER("member"),
    ;

    public static final Codec<MemberRole> CODEC = CodecUtil.fromEnumStr(MemberRole.class, it -> it.type);

    private final String type;
}
