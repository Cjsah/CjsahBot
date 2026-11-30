package net.cjsah.bot.core.data.opcode;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.util.List;

public record LoginPacket(String token, long intents, List<Integer> shards, JsonObject properties) {
    public static final Codec<LoginPacket> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("token").forGetter(LoginPacket::token),
        Codec.LONG.fieldOf("intents").forGetter(LoginPacket::intents),
        Codec.INT.listOf().fieldOf("shard").forGetter(LoginPacket::shards),
        ExtraCodecs.JSON_OBJECT.fieldOf("properties").forGetter(LoginPacket::properties)
    ).apply(instance, LoginPacket::new));

    public static LoginPacket minimize(String token, int intents) {
        return new LoginPacket("QQBot " + token, intents, List.of(0, 1), new JsonObject());
    }
}
