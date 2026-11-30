package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;
import java.util.Optional;

public record GroupInfoResponse(
    String id,
    String name,
    String description,
    String category,
    List<String> tags,
    int memberCount,
    String openid
) {
    public static final Codec<GroupInfoResponse> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("group_openid").forGetter(GroupInfoResponse::id),
        Codec.STRING.fieldOf("group_name").forGetter(GroupInfoResponse::name),
        Codec.STRING.fieldOf("group_finger_memo").forGetter(GroupInfoResponse::description),
        Codec.STRING.fieldOf("group_class_text").forGetter(GroupInfoResponse::category),
        Codec.STRING.listOf().fieldOf("group_tags").forGetter(GroupInfoResponse::tags),
        Codec.INT.fieldOf("group_member_num").forGetter(GroupInfoResponse::memberCount),
        Codec.STRING.optionalFieldOf("union_group_openid", "").forGetter(GroupInfoResponse::openid)
    ).apply(instance, GroupInfoResponse::new));
}
