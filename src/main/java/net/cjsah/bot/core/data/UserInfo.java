package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record UserInfo(
    String id,
    String name,
    String avatar,
    boolean bot,

    String nickName,
    MemberRole role,
    boolean group
) {
    public static final Codec<UserInfo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("union_openid").forGetter(UserInfo::id),
        Codec.STRING.fieldOf("username").forGetter(UserInfo::name),
        Codec.STRING.fieldOf("avatar").forGetter(UserInfo::avatar),
        Codec.BOOL.fieldOf("bot").forGetter(UserInfo::bot),
        Codec.STRING.optionalFieldOf("member_nickname", "").forGetter(UserInfo::nickName),
        MemberRole.CODEC.optionalFieldOf("member_role", MemberRole.NONE).forGetter(UserInfo::role)
    ).apply(instance, UserInfo::new));

    public UserInfo(String id, String name, String avatar, boolean bot, String nickName, MemberRole role) {
        this(id, name, avatar, bot, nickName, role, role != MemberRole.NONE);
    }

    public String getShowName() {
        return this.nickName == null ? this.name : this.nickName;
    }
}
