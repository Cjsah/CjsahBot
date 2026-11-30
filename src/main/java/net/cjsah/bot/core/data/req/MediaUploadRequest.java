package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.api.ApiRequestBody;
import net.cjsah.bot.core.util.CodecUtil;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.util.Optional;

public record MediaUploadRequest(
    Integer fileType,
    String url,
    String fileName,
    String fileData,
    String uploadId,
    Boolean sendMessage
) implements ApiRequestBody {
    public static final Codec<MediaUploadRequest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.INT.optionalFieldOf("file_type").forGetter(value -> Optional.ofNullable(value.fileType())),
        Codec.STRING.optionalFieldOf("url").forGetter(value -> Optional.ofNullable(value.url())),
        Codec.STRING.optionalFieldOf("file_name").forGetter(value -> Optional.ofNullable(value.fileName())),
        Codec.STRING.optionalFieldOf("file_data").forGetter(value -> Optional.ofNullable(value.fileData())),
        Codec.STRING.optionalFieldOf("upload_id").forGetter(value -> Optional.ofNullable(value.uploadId())),
        Codec.BOOL.optionalFieldOf("srv_send_msg").forGetter(value -> Optional.ofNullable(value.sendMessage()))
    ).apply(instance, (fileType, url, fileName, fileData, uploadId, sendMessage) -> new MediaUploadRequest(
        fileType.orElse(null),
        url.orElse(null),
        fileName.orElse(null),
        fileData.orElse(null),
        uploadId.orElse(null),
        sendMessage.orElse(null)
    )));

    @Override
    public String payload() {
        return CodecUtil.encode(CODEC, this).orThrow();
    }

    public static MediaUploadRequest fromBytes(int fileType, String fileName, byte[] bytes, boolean sendMessage) {
        String fileData = ExtraCodecs.base64(bytes);
        return new MediaUploadRequest(fileType, null, fileName, fileData, null, sendMessage);
    }

    public static MediaUploadRequest fromUploadId(int fileType, String fileName, String uploadId, boolean sendMessage) {
        return new MediaUploadRequest(fileType, null, fileName, null, uploadId, sendMessage);
    }
}
