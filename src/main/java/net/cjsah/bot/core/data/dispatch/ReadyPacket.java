package net.cjsah.bot.core.data.dispatch;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.data.BotInfo;

import java.util.List;

public record ReadyPacket(int version, String session, BotInfo user, List<Integer> shard) {
    public static final Codec<ReadyPacket> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.INT.fieldOf("version").forGetter(ReadyPacket::version),
        Codec.STRING.fieldOf("session_id").forGetter(ReadyPacket::session),
        BotInfo.CODEC_SIMPLE.fieldOf("user").forGetter(ReadyPacket::user),
        Codec.INT.listOf().fieldOf("shard").forGetter(ReadyPacket::shard)
    ).apply(instance, ReadyPacket::new));
}
