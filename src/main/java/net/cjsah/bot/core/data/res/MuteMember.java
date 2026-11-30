package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.RequiredArgsConstructor;
import net.cjsah.bot.core.util.CodecUtil;

public record MuteMember(
    Operation operation,
    String memberId,
    String expiresAt
) {
    public static final Codec<MuteMember> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Operation.CODEC.fieldOf("op").forGetter(MuteMember::operation),
        Codec.STRING.fieldOf("member_openid").forGetter(MuteMember::memberId),
        Codec.STRING.optionalFieldOf("mute_expire_at", "").forGetter(MuteMember::expiresAt)
    ).apply(instance, MuteMember::new));

    @RequiredArgsConstructor
    public enum Operation {
        ADD("add"),
        UPDATE("update"),
        DELETE("del"),
        ;

        public static final Codec<Operation> CODEC = CodecUtil.fromEnumValue(Operation.class, it -> it.type, Codec.STRING);
        private final String type;
    }
}
