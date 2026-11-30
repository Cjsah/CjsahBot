package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.data.MemberRole;
import net.cjsah.bot.core.data.ReceiveSetting;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.time.OffsetDateTime;

public record GroupBotStateResponse(
    String openid,
    OffsetDateTime joinedTime,
    boolean allowProactiveMessage,
    ReceiveSetting setting,
    MemberRole role
) {
    public static final Codec<GroupBotStateResponse> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("member_openid").forGetter(GroupBotStateResponse::openid),
        ExtraCodecs.ISO8601_DATE.fieldOf("joined_at").forGetter(GroupBotStateResponse::joinedTime),
        Codec.BOOL.fieldOf("allow_proactive_msg").forGetter(GroupBotStateResponse::allowProactiveMessage),
        ReceiveSetting.CODEC.fieldOf("recv_msg_setting").forGetter(GroupBotStateResponse::setting),
        MemberRole.CODEC.fieldOf("member_role").forGetter(GroupBotStateResponse::role)
    ).apply(instance, GroupBotStateResponse::new));
}
