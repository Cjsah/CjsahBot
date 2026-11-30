package net.cjsah.bot.core.data.res;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

public record FriendInfoResponse(
    String openid,
    String username,
    String avatar,
    boolean allowProactiveMessage
) {
    public static final Codec<FriendInfoResponse> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.optionalFieldOf("union_openid", "").forGetter(FriendInfoResponse::openid),
        Codec.STRING.fieldOf("username").forGetter(FriendInfoResponse::username),
        Codec.STRING.fieldOf("avatar").forGetter(FriendInfoResponse::avatar),
        Codec.BOOL.fieldOf("allow_proactive_msg").forGetter(FriendInfoResponse::allowProactiveMessage)
    ).apply(instance, FriendInfoResponse::new));
}
