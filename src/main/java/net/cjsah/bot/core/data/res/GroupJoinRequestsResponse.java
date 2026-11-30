package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public record GroupJoinRequestsResponse(List<GroupJoinRequest> requests, String nextCursor) implements Page<GroupJoinRequest> {
    public static final Codec<GroupJoinRequestsResponse> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        GroupJoinRequest.CODEC.listOf().optionalFieldOf("list", List.of()).forGetter(GroupJoinRequestsResponse::requests),
        Codec.STRING.optionalFieldOf("next_cursor", "").forGetter(GroupJoinRequestsResponse::nextCursor)
    ).apply(instance, GroupJoinRequestsResponse::new));

    @Override
    public List<GroupJoinRequest> list() {
        return this.requests;
    }

}
