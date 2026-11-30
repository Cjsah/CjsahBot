package net.cjsah.bot.core.data.req;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record CardInfo(
    String title,
    String description,
    String url,
    String picUrl
) {
    public static final Codec<CardInfo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("title").forGetter(CardInfo::title),
        Codec.STRING.fieldOf("description").forGetter(CardInfo::description),
        Codec.STRING.fieldOf("url").forGetter(CardInfo::url),
        Codec.STRING.fieldOf("pic_url").forGetter(CardInfo::picUrl)
    ).apply(instance, CardInfo::new));

}
