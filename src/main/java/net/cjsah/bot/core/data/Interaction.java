package net.cjsah.bot.core.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.util.CodecUtil;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.time.OffsetDateTime;

public record Interaction(
    String id,
    String applicationId,
    int type,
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
        Codec.INT.fieldOf("type").forGetter(Interaction::type),
        Scene.CODEC.fieldOf("scene").forGetter(Interaction::scene),
        Data.CODEC.fieldOf("data").codec().fieldOf("resolved").forGetter(Interaction::data),
        Codec.STRING.optionalFieldOf("group_member_openid", "").forGetter(Interaction::groupMemberOpenId),
        Codec.STRING.optionalFieldOf("group_openid", "").forGetter(Interaction::groupOpenId),
        Codec.STRING.optionalFieldOf("user_openid", "").forGetter(Interaction::userOpenId),
        ExtraCodecs.ISO8601_DATE.fieldOf("timestamp").forGetter(Interaction::time)
    ).apply(instance, Interaction::new));

    public record Data(int type, JsonObject resolved) {
        public static final Codec<Data> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("type").forGetter(Data::type),
            ExtraCodecs.JSON_OBJECT.optionalFieldOf("resolved", new JsonObject()).forGetter(Data::resolved)
        ).apply(instance, Data::new));

        public Data {
            resolved = resolved.deepCopy();
        }

        public String buttonData() {
            if (this.resolved.get("button_data") instanceof JsonPrimitive value && value.isString()) {
                return value.getAsString();
            }
            return "";
        }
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
