package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record AtUser(
    boolean you,
    AtScope scope,
    String name,

    boolean bot,

    String id,
    String nickName,
    MemberRole role
) {
    public static final Codec<AtUser> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.BOOL.fieldOf("is_you").forGetter(AtUser::you),
        AtScope.CODEC.fieldOf("scope").forGetter(AtUser::scope),
        Codec.STRING.fieldOf("username").forGetter(AtUser::name),
        Codec.BOOL.optionalFieldOf("bot", false).forGetter(AtUser::bot),
        Codec.STRING.optionalFieldOf("member_openid", "").forGetter(AtUser::id),
        Codec.STRING.optionalFieldOf("member_nickname", "").forGetter(AtUser::nickName),
        MemberRole.CODEC.optionalFieldOf("member_role", MemberRole.NONE).forGetter(AtUser::role)
    ).apply(instance, AtUser::new));

    public String getShowName() {
        return this.nickName.isBlank() ? this.name : this.nickName;
    }
}
