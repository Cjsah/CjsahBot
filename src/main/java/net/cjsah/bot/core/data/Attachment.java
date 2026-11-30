package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record Attachment(
    String type,
    String name,
    int size,
    String url,
    int width,
    int height,
    String voiceUrl,
    String voiceText
) {
    public static final Codec<Attachment> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("content_type").forGetter(Attachment::type),
        Codec.STRING.fieldOf("filename").forGetter(Attachment::name),
        Codec.INT.fieldOf("size").forGetter(Attachment::size),
        Codec.STRING.fieldOf("url").forGetter(Attachment::url),
        Codec.INT.optionalFieldOf("width", 0).forGetter(Attachment::width),
        Codec.INT.optionalFieldOf("height", 0).forGetter(Attachment::height),
        Codec.STRING.optionalFieldOf("voice_wav_url", "").forGetter(Attachment::voiceUrl),
        Codec.STRING.optionalFieldOf("asr_refer_text", "").forGetter(Attachment::voiceText)
    ).apply(instance, Attachment::new));
}
