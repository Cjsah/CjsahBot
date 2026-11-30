package net.cjsah.bot.core.qq;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.cjsah.bot.core.data.opcode.HelloPacket;
import net.cjsah.bot.core.data.opcode.LoginPacket;
import net.cjsah.bot.core.data.opcode.SessionResumePacket;
import net.cjsah.bot.core.util.CodecUtil;
import net.cjsah.bot.core.util.ExtraCodecs;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum Opcode {
    DISPATCH(0),
    HEARTBEAT(1),
    IDENTIFY(2, LoginPacket.CODEC),
    RESUME(6, SessionResumePacket.CODEC),
    RECONNECT(7),
    INVALID_SESSION(9),
    HELLO(10, HelloPacket.CODEC),
    HEARTBEAT_ACK(11);

    public static final Codec<Opcode> CODEC = CodecUtil.fromEnumValue(Opcode.class, Opcode::code, Codec.INT);

    private final int code;
    private final Codec<?> dataCodec;

    Opcode(int code) {
        this(code, ExtraCodecs.JSON);
    }

    public static Data of(Opcode opcode, JsonElement data) {
        return new Data("", opcode, data, 0L, OpEvent.NONE);
    }

    @SuppressWarnings("unchecked")
    public static <T> Data of(Opcode opcode, T data) {
        JsonElement element = CodecUtil.encodeOrigin((Codec<? super T>) opcode.dataCodec, data).orThrow();
        return of(opcode, element);
    }

    public record Data(String id, Opcode opcode, JsonElement data, long sequence, OpEvent type) {
        public static final Codec<Data> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.optionalFieldOf("id", "").forGetter(Data::id),
            Opcode.CODEC.fieldOf("op").forGetter(Data::opcode),
            ExtraCodecs.JSON.optionalFieldOf("d", JsonNull.INSTANCE).forGetter(Data::data),
            Codec.LONG.optionalFieldOf("s", 0L).forGetter(Data::sequence),
            OpEvent.CODEC.optionalFieldOf("t", OpEvent.NONE).forGetter(Data::type)
        ).apply(instance, Data::new));

        public <T> T decodeData(Class<T> type) {
            Codec<?> codec = this.opcode == Opcode.DISPATCH ? this.type.dataCodec() : this.opcode.dataCodec();
            return CodecUtil.decode(codec, this.data).mapLeft(type::cast).orThrow();
        }

        public <T> OpEvent.Data<T> eventData() {
            return OpEvent.Data.of(this.type, this.data);
        }
    }
}
