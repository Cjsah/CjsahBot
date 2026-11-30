package net.cjsah.bot.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record BotInfo(String id, String name, boolean bot, String avatar, String openid) {
    public static final Codec<BotInfo> CODEC_SIMPLE = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("id").forGetter(BotInfo::id),
        Codec.STRING.fieldOf("username").forGetter(BotInfo::name),
        Codec.BOOL.fieldOf("bot").forGetter(BotInfo::bot)
    ).apply(instance, BotInfo::new));

    public static final Codec<BotInfo> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("id").forGetter(BotInfo::id),
        Codec.STRING.fieldOf("username").forGetter(BotInfo::name),
        Codec.BOOL.fieldOf("bot").forGetter(BotInfo::bot),
        Codec.STRING.fieldOf("avatar").forGetter(BotInfo::avatar),
        Codec.STRING.optionalFieldOf("union_openid", "").forGetter(BotInfo::openid)
    ).apply(instance, BotInfo::new));

    public BotInfo(String id, String name, boolean bot) {
        this(id, name, bot, null, null);
    }
}
