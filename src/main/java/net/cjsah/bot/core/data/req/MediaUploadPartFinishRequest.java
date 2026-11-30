package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.api.ApiRequestBody;
import net.cjsah.bot.core.util.CodecUtil;

public record MediaUploadPartFinishRequest(
    String uploadId,
    int partIndex,
    String blockSize,
    String md5
) implements ApiRequestBody {
    public static final Codec<MediaUploadPartFinishRequest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("upload_id").forGetter(MediaUploadPartFinishRequest::uploadId),
        Codec.INT.fieldOf("part_index").forGetter(MediaUploadPartFinishRequest::partIndex),
        Codec.STRING.fieldOf("block_size").forGetter(MediaUploadPartFinishRequest::blockSize),
        Codec.STRING.fieldOf("md5").forGetter(MediaUploadPartFinishRequest::md5)
    ).apply(instance, MediaUploadPartFinishRequest::new));

    @Override
    public String payload() {
        return CodecUtil.encode(CODEC, this).orThrow();
    }
}
