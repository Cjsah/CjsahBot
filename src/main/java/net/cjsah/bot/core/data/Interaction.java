package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.util.CodecUtil;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.time.OffsetDateTime;
import java.util.List;

public record Interaction(
    String id,
    String applicationId,
    Type type,
    Scene scene,
    Data data,
    String groupMemberOpenId,
    String groupOpenId,
    String userOpenId,
    OffsetDateTime time
) {
    public static final Codec<Interaction> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("id").forGetter(Interaction::id),
        Codec.STRING.fieldOf("application_id").forGetter(Interaction::applicationId),
        Type.CODEC.fieldOf("type").forGetter(Interaction::type),
        Scene.CODEC.fieldOf("scene").forGetter(Interaction::scene),
        Data.CODEC.optionalFieldOf("resolved", Data.EMPTY).codec().fieldOf("data").forGetter(Interaction::data),
        Codec.STRING.optionalFieldOf("group_member_openid", "").forGetter(Interaction::groupMemberOpenId),
        Codec.STRING.optionalFieldOf("group_openid", "").forGetter(Interaction::groupOpenId),
        Codec.STRING.optionalFieldOf("user_openid", "").forGetter(Interaction::userOpenId),
        ExtraCodecs.ISO8601_DATE.fieldOf("timestamp").forGetter(Interaction::time)
    ).apply(instance, Interaction::new));

    public record Data(
        String buttonData,
        String buttonId,
        String userId,
        String featureId,
        String messageId,
        String feedbackOpt,
        int checked,
        String action,
        List<String> messageScene,
        AuthorizeData authorizeData
    ) {
        private static final Data EMPTY = new Data("", "", "", "", "", "", 0, "", List.of(), AuthorizeData.EMPTY);

        public static final Codec<Data> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("button_data", "").forGetter(Data::buttonData),
            Codec.STRING.optionalFieldOf("button_id", "").forGetter(Data::buttonId),
            Codec.STRING.optionalFieldOf("user_id", "").forGetter(Data::userId),
            Codec.STRING.optionalFieldOf("feature_id", "").forGetter(Data::featureId),
            Codec.STRING.optionalFieldOf("message_id", "").forGetter(Data::messageId),
            Codec.STRING.optionalFieldOf("feedback_opt", "").forGetter(Data::feedbackOpt),
            Codec.INT.optionalFieldOf("checked", 0).forGetter(Data::checked),
            Codec.STRING.optionalFieldOf("action", "").forGetter(Data::action),
            Codec.STRING.listOf().fieldOf("ext").codec().optionalFieldOf("message_scene", List.of()).forGetter(Data::messageScene),
            AuthorizeData.CODEC.optionalFieldOf("authorize_data", AuthorizeData.EMPTY).forGetter(Data::authorizeData)
        ).apply(instance, Data::new));

        public Data {
            messageScene = List.copyOf(messageScene);
        }
    }

    public record AuthorizeData(String optScene, String scope) {
        private static final AuthorizeData EMPTY = new AuthorizeData("", "");

        public static final Codec<AuthorizeData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("opt_scene", "").forGetter(AuthorizeData::optScene),
            Codec.STRING.optionalFieldOf("scope", "").forGetter(AuthorizeData::scope)
        ).apply(instance, AuthorizeData::new));
    }

    @RequiredArgsConstructor
    public enum Type {
        INLINE_KEYBOARD(11, true),
        CALLBACK_COMMAND(12, true),
        MESSAGE_FEEDBACK(13, false),
        CLEAR_SESSION(14, false),
        STORY(15, false),
        SWITCH_MODEL(16, false),
        USER_AUTHORIZE(18, false),
        GROUP_AUTHORIZE(19, false),
        ;

        public static final Codec<Type> CODEC = CodecUtil.fromEnumValue(Type.class, it -> it.code, Codec.INT);

        private final int code;
        @Getter
        private final boolean callback;
    }

    @RequiredArgsConstructor
    public enum Scene {
        GUILD("guild"),
        GROUP("group"),
        C2C("c2c"),
        ;

        public static final Codec<Scene> CODEC = CodecUtil.fromEnumStr(Scene.class, it -> it.value);

        private final String value;
    }
}
