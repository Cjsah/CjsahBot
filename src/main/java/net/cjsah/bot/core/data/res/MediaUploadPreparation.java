package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.util.List;
import java.util.Optional;

public record MediaUploadPreparation(String uploadId, long blockSize, List<Part> parts, Optional<Config> config) {
    public static final Codec<MediaUploadPreparation> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("upload_id").forGetter(MediaUploadPreparation::uploadId),
        ExtraCodecs.STR_TO_LONG.fieldOf("block_size").forGetter(MediaUploadPreparation::blockSize),
        Part.CODEC.listOf().optionalFieldOf("parts", List.of()).forGetter(MediaUploadPreparation::parts),
        Config.CODEC.optionalFieldOf("upload_config").forGetter(MediaUploadPreparation::config)
    ).apply(instance, MediaUploadPreparation::new));

    public record Part(int index, String presignedUrl, long blockSize) {
        public static final Codec<Part> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("index").forGetter(Part::index),
            Codec.STRING.fieldOf("presigned_url").forGetter(Part::presignedUrl),
            ExtraCodecs.STR_TO_LONG.fieldOf("block_size").forGetter(Part::blockSize)
        ).apply(instance, Part::new));
    }

    public record Config(int concurrency, int retryTimeout, int retryDelay) {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("concurrency", 1).forGetter(Config::concurrency),
            Codec.INT.optionalFieldOf("retry_timeout", 300).forGetter(Config::retryTimeout),
            Codec.INT.optionalFieldOf("retry_delay", 1).forGetter(Config::retryDelay)
        ).apply(instance, Config::new));
    }
}
