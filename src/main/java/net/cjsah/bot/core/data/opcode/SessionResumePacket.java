package net.cjsah.bot.core.data.opcode;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record SessionResumePacket(String token, String session, long sequence) {
    public static final Codec<SessionResumePacket> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("token").forGetter(SessionResumePacket::token),
        Codec.STRING.fieldOf("session_id").forGetter(SessionResumePacket::session),
        Codec.LONG.fieldOf("seq").forGetter(SessionResumePacket::sequence)
    ).apply(instance, SessionResumePacket::new));
}
