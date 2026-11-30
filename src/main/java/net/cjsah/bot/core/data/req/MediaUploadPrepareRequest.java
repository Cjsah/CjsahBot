package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.api.ApiRequestBody;
import net.cjsah.bot.core.util.CodecUtil;

import java.util.Optional;

public record MediaUploadPrepareRequest(
    int fileType,
    String fileSize,
    String fileName,
    String md5,
    String sha1,
    String md5Prefix
) implements ApiRequestBody {
    public static final Codec<MediaUploadPrepareRequest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.INT.fieldOf("file_type").forGetter(MediaUploadPrepareRequest::fileType),
        Codec.STRING.fieldOf("file_size").forGetter(MediaUploadPrepareRequest::fileSize),
        Codec.STRING.fieldOf("file_name").forGetter(MediaUploadPrepareRequest::fileName),
        Codec.STRING.fieldOf("md5").forGetter(MediaUploadPrepareRequest::md5),
        Codec.STRING.fieldOf("sha1").forGetter(MediaUploadPrepareRequest::sha1),
        Codec.STRING.optionalFieldOf("md5_10m").forGetter(value -> Optional.ofNullable(value.md5Prefix()))
    ).apply(instance, (fileType, fileSize, fileName, md5, sha1, md5Prefix) -> new MediaUploadPrepareRequest(
        fileType,
        fileSize,
        fileName,
        md5,
        sha1,
        md5Prefix.orElse(null)
    )));

    @Override
    public String payload() {
        return CodecUtil.encode(CODEC, this).orThrow();
    }
}
