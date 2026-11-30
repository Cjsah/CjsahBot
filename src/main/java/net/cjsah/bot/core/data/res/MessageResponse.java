package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.time.OffsetDateTime;
import java.util.Optional;

public record MessageResponse(String id, OffsetDateTime time, Optional<ExtInfo> ext) {
    public static final Codec<MessageResponse> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("id").forGetter(MessageResponse::id),
        ExtraCodecs.ISO8601_DATE.fieldOf("timestamp").forGetter(MessageResponse::time),
        ExtInfo.CODEC.optionalFieldOf("ext_info").forGetter(MessageResponse::ext)
    ).apply(instance, MessageResponse::new));

    public record ExtInfo(String ref) {
        public static final Codec<ExtInfo> CODEC = Codec.STRING
            .fieldOf("ref_idx")
            .xmap(ExtInfo::new, ExtInfo::ref)
            .codec();
    }
}
