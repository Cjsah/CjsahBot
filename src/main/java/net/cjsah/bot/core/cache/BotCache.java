package net.cjsah.bot.core.cache;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import net.cjsah.bot.core.data.res.GroupInfoResponse;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.atomic.AtomicLong;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class BotCache {
    public static final AtomicLong SEQUENCE = new AtomicLong(0);

    private static final GroupCache GROUPS = new GroupCache();

    /** 返回最近一次获取的群信息，缓存未命中时返回 {@code null}，并在未命中或过期时将刷新请求加入队列。 */
    public static @Nullable GroupInfoResponse getGroupInfo(String openid) {
        return GROUPS.get(openid);
    }
}
