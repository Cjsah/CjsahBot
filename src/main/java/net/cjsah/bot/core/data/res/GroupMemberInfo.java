package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.data.MemberRole;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.time.OffsetDateTime;

public record GroupMemberInfo(
    String id,
    String openid,
    String username,
    MemberRole role,
    boolean bot,
    OffsetDateTime joinedTime
) {
    public static final Codec<GroupMemberInfo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("member_openid").forGetter(GroupMemberInfo::id),
        Codec.STRING.optionalFieldOf("union_openid", "").forGetter(GroupMemberInfo::openid),
        Codec.STRING.fieldOf("username").forGetter(GroupMemberInfo::username),
        MemberRole.CODEC.fieldOf("member_role").forGetter(GroupMemberInfo::role),
        Codec.BOOL.fieldOf("bot").forGetter(GroupMemberInfo::bot),
        ExtraCodecs.ISO8601_DATE.fieldOf("joined_at").forGetter(GroupMemberInfo::joinedTime)
    ).apply(instance, GroupMemberInfo::new));
}
