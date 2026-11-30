package net.cjsah.bot.core.data.opcode;

import com.mojang.serialization.Codec;

public record HelloPacket(long heartbeatInterval) {
    public static final Codec<HelloPacket> CODEC = Codec.LONG
        .fieldOf("heartbeat_interval")
        .xmap(HelloPacket::new, HelloPacket::heartbeatInterval)
        .codec();

}
