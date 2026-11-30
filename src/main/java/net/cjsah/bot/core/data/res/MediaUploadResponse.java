package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.Optional;

public record MediaUploadResponse(String fileUuid, String fileInfo, int ttl, Optional<String> messageId, Optional<String> rawUrl) {
    public static final Codec<MediaUploadResponse> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("file_uuid").forGetter(MediaUploadResponse::fileUuid),
        Codec.STRING.fieldOf("file_info").forGetter(MediaUploadResponse::fileInfo),
        Codec.INT.fieldOf("ttl").forGetter(MediaUploadResponse::ttl),
        Codec.STRING.optionalFieldOf("id").forGetter(MediaUploadResponse::messageId),
        Codec.STRING.optionalFieldOf("raw_url").forGetter(MediaUploadResponse::rawUrl)
    ).apply(instance, MediaUploadResponse::new));
}
