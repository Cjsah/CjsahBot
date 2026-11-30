package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.api.ApiRequestBody;
import net.cjsah.bot.core.util.CodecUtil;

public record ShareLinkRequest(String callback) implements ApiRequestBody {
    public static final Codec<ShareLinkRequest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("callback_data").forGetter(ShareLinkRequest::callback)
    ).apply(instance, ShareLinkRequest::new));

    @Override
    public String payload() {
        return CodecUtil.encode(CODEC, this).orThrow();
    }
}
