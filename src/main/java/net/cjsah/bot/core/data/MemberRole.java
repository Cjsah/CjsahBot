package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.util.CodecUtil;

@RequiredArgsConstructor
public enum MemberRole {
    NONE("none"),
    MEMBER("member"),
    ADMIN("admin"),
    OWNER("owner"),
    ;

    public static final Codec<MemberRole> CODEC = CodecUtil.fromEnumStr(MemberRole.class, it -> it.type);

    private final String type;

    private boolean isAdmin() {
        return this == ADMIN || this == OWNER;
    }

    private boolean isOwner() {
        return this == OWNER;
    }
}
