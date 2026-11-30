package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.api.ApiRequestBody;
import net.cjsah.bot.core.util.CodecUtil;

import java.util.Optional;

public record GroupJoinReviewRequest(
    String requestId,
    boolean approve,
    String rejectReason,
    Boolean addToBlacklist
) implements ApiRequestBody {
    public static final Codec<GroupJoinReviewRequest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("join_request_id").forGetter(GroupJoinReviewRequest::requestId),
        Codec.STRING.fieldOf("op")
            .xmap("approve"::equals, it -> it ? "approve" : "decline")
            .forGetter(GroupJoinReviewRequest::approve),
        Codec.STRING.optionalFieldOf("reject_reason", "").forGetter(GroupJoinReviewRequest::rejectReason),
        Codec.BOOL.optionalFieldOf("add_to_member_blacklist", false).forGetter(GroupJoinReviewRequest::addToBlacklist)
    ).apply(instance, GroupJoinReviewRequest::new));

    @Override
    public String payload() {
        return CodecUtil.encode(CODEC, this).orThrow();
    }

    public static GroupJoinReviewRequest accept(String requestId) {
        return new GroupJoinReviewRequest(requestId, true, "", false);
    }

    public static GroupJoinReviewRequest reject(String requestId, String reason, boolean addToBlacklist) {
        return new GroupJoinReviewRequest(requestId, false, reason, addToBlacklist);
    }
}
