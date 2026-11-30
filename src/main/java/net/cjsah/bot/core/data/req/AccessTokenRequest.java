package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.api.ApiRequestBody;
import net.cjsah.bot.core.util.CodecUtil;
import org.jspecify.annotations.NonNull;

public record AccessTokenRequest(String appId, String appSecret) implements ApiRequestBody {
    public static final Codec<AccessTokenRequest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("appId").forGetter(AccessTokenRequest::appId),
        Codec.STRING.fieldOf("clientSecret").forGetter(AccessTokenRequest::appSecret)
    ).apply(instance, AccessTokenRequest::new));

    @Override
    public String payload() {
        return CodecUtil.encode(CODEC, this).orThrow();
    }

    @Override
    public @NonNull String toString() {
        return "AccessTokenRequest[appId=" + this.appId + "]";
    }
}
