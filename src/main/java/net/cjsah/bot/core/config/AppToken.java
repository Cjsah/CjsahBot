package net.cjsah.bot.core.config;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.time.Duration;
import java.time.Instant;

@Data
@Accessors(fluent = true)
@RequiredArgsConstructor
public class AppToken {
    private static final AppToken DEFAULT = new AppToken("", 0L, "", 0L);

    public static final Codec<AppToken> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("access_token").forGetter(AppToken::token),
        ExtraCodecs.STR_TO_LONG.fieldOf("expires_in").forGetter(AppToken::expire)
    ).apply(instance, AppToken::new));

    private final String token;
    private final long expire;
    private final String session;
    private final long sequence;

    public AppToken(String token, long expire) {
        this(token, expire, "", 0);
    }

    public boolean hasReusableToken() {
        long time = Instant.now().plus(Duration.ofMinutes(5)).getEpochSecond();
        return !this.token.isBlank() && this.expire > time;
    }

    public AppToken copyToken() {
        return new AppToken(this.token, this.expire, this.session, this.sequence);
    }
}
