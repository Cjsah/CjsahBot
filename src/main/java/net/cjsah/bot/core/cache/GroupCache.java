package net.cjsah.bot.core.cache;

import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.api.BotApiClient;
import net.cjsah.bot.core.data.res.GroupInfoResponse;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Slf4j
final class GroupCache {
    private static final long EXPIRE_NANOS = TimeUnit.MINUTES.toNanos(10);

    private final Map<String, GroupEntry> entries = new HashMap<>();
    private final Set<String> pending = new HashSet<>();
    private final ExecutorService queue = Executors.newSingleThreadExecutor(
        Thread.ofVirtual().name("qq-group-cache").inheritInheritableThreadLocals(false).factory()
    );

    synchronized @Nullable GroupInfoResponse get(String openid) {
        if (openid.isBlank()) {
            return null;
        }
        GroupEntry entry = this.entries.get(openid);
        if ((entry == null || System.nanoTime() - entry.refreshedAt() >= EXPIRE_NANOS)
            && this.pending.add(openid)) {
            this.queue.execute(() -> this.refresh(openid));
        }
        return entry == null ? null : entry.info();
    }

    private void refresh(String openid) {
        GroupInfoResponse info = null;
        try {
            info = BotApiClient.getGroupInfo(openid);
        } catch (RuntimeException failure) {
            log.warn("群信息刷新失败，群 OpenID={}，异常={}", openid, failure.getClass().getSimpleName());
        } finally {
            synchronized (this) {
                if (info != null) {
                    this.entries.put(openid, new GroupEntry(info, System.nanoTime()));
                }
                this.pending.remove(openid);
            }
        }
    }

    private record GroupEntry(GroupInfoResponse info, long refreshedAt) {
    }
}
