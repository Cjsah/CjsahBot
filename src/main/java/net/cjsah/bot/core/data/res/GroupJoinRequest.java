package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.data.MemberJoinType;
import net.cjsah.bot.core.util.CodecUtil;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.time.OffsetDateTime;
import java.util.List;

public record GroupJoinRequest(
    String requestId,
    String openid,
    String memberId,
    String username,
    OffsetDateTime requestTime,
    MemberJoinType type,
    String inviterOpenId,
    boolean bot,
    Verification verification
) {
    public static final Codec<GroupJoinRequest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("join_request_id").forGetter(GroupJoinRequest::requestId),
        Codec.STRING.optionalFieldOf("union_openid", "").forGetter(GroupJoinRequest::openid),
        Codec.STRING.fieldOf("member_openid").forGetter(GroupJoinRequest::memberId),
        Codec.STRING.fieldOf("username").forGetter(GroupJoinRequest::username),
        ExtraCodecs.ISO8601_DATE.fieldOf("apply_at").forGetter(GroupJoinRequest::requestTime),
        MemberJoinType.CODEC.fieldOf("apply_source").forGetter(GroupJoinRequest::type),
        Codec.STRING.optionalFieldOf("invited_by", "").forGetter(GroupJoinRequest::inviterOpenId),
        Codec.BOOL.fieldOf("bot").forGetter(GroupJoinRequest::bot),
        Verification.CODEC.optionalFieldOf("verify_info", Verification.EMPTY).forGetter(GroupJoinRequest::verification)
    ).apply(instance, GroupJoinRequest::new));


    public record Verification(Type method, String message, List<ReviewQuestion> questions) {
        public static final Codec<Verification> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Type.CODEC.fieldOf("method").forGetter(Verification::method),
            Codec.STRING.optionalFieldOf("verify_message", "").forGetter(Verification::message),
            ReviewQuestion.CODEC.listOf().optionalFieldOf("review_qa_list", List.of()).forGetter(Verification::questions)
        ).apply(instance, Verification::new));

        public static final Verification EMPTY = new Verification(Type.NONE, "", List.of());

        @RequiredArgsConstructor
        public enum Type {
            NONE(""),
            MESSAGE("verify_message"),
            QUESTION("invited"),
            ;

            public static final Codec<Type> CODEC = CodecUtil.fromEnumStr(Type.class, it -> it.type);

            private final String type;
        }
    }

    public record ReviewQuestion(String question, String answer) {
        public static final Codec<ReviewQuestion> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("question").forGetter(ReviewQuestion::question),
            Codec.STRING.fieldOf("answer").forGetter(ReviewQuestion::answer)
        ).apply(instance, ReviewQuestion::new));
    }

}
