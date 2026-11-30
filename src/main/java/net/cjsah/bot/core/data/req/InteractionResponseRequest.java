package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.api.ApiRequestBody;
import net.cjsah.bot.core.data.InteractionCode;
import net.cjsah.bot.core.util.CodecUtil;

public record InteractionResponseRequest(InteractionCode code) implements ApiRequestBody {
    public static final Codec<InteractionResponseRequest> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        InteractionCode.CODEC.fieldOf("code").forGetter(InteractionResponseRequest::code)
    ).apply(instance, InteractionResponseRequest::new));

    @Override
    public String payload() {
        return CodecUtil.encode(CODEC, this).orThrow();
    }
}
