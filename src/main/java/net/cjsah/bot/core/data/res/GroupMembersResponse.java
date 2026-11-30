package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

public record GroupMembersResponse(List<GroupMemberInfo> members, String nextCursor) implements Page<GroupMemberInfo> {
    public static final Codec<GroupMembersResponse> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        GroupMemberInfo.CODEC.listOf().optionalFieldOf("members", List.of()).forGetter(GroupMembersResponse::members),
        Codec.STRING.optionalFieldOf("next_cursor", "").forGetter(GroupMembersResponse::nextCursor)
    ).apply(instance, GroupMembersResponse::new));

    @Override
    public List<GroupMemberInfo> list() {
        return this.members;
    }
}
