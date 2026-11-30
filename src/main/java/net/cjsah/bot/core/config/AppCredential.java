package net.cjsah.bot.core.config;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.io.IORuntimeException;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.SneakyThrows;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.AppPaths;
import net.cjsah.bot.core.cache.BotCache;
import net.cjsah.bot.core.util.CodecUtil;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;

@Slf4j
@Data
@Accessors(fluent = true)
@EqualsAndHashCode(callSuper = true)
public class AppCredential extends AppToken {
    private static final Duration REFRESH_WINDOW = Duration.ofMinutes(5);
    private static final AppCredential DEFAULT = new AppCredential("", "", "", 0L, "", 0L);

    private final String appId;
    private final String appSecret;

    private static final Codec<AppCredential> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("appId").forGetter(AppCredential::appId),
        Codec.STRING.fieldOf("appSecret").forGetter(AppCredential::appSecret),
        Codec.STRING.optionalFieldOf("token", "").forGetter(AppCredential::token),
        Codec.LONG.optionalFieldOf("expire", 0L).forGetter(AppCredential::expire),
        Codec.STRING.optionalFieldOf("session", "").forGetter(AppCredential::session),
        Codec.LONG.optionalFieldOf("sequence", 0L).forGetter(AppCredential::sequence)
    ).apply(instance, AppCredential::new));

    public AppCredential(String appId, String appSecret, String token, long expire, String session, long sequence) {
        super(token, expire, session, sequence);
        this.appId = appId;
        this.appSecret = appSecret;
    }

    public void requireClientCredentials() {
        if (this.appId.isBlank() || this.appSecret.isBlank()) {
            throw new IllegalStateException("请在 " + AppPaths.CREDENTIAL_FILE.getFileName() + " 中填写 QQ 开放平台的 appId 和 appSecret");
        }
    }

    public AppCredential ofToken(AppToken token) {
        long expire = Instant.now().getEpochSecond() + token.expire();
        return selfUpdate(() -> new AppCredential(this.appId, this.appSecret, token.token(), expire, this.session(), this.sequence()));
    }

    public AppCredential ofSession(String session) {
        if (session.equals(this.session())) return this;
        AppCredential updated = new AppCredential(this.appId, this.appSecret, this.token(), this.expire(), session, 0L);
        updated.save();
        BotCache.SEQUENCE.set(0);
        return updated;
    }

    public AppCredential clearSession() {
        return this.ofSession("");
    }

    public AppCredential saveSequence(String sessionId) {
        if (this.session().isBlank() || !this.session().equals(sessionId)) {
            log.debug("跳过事件序号保存，凭据中的会话不存在或与当前会话不匹配");
            return this;
        }
        long sequence = BotCache.SEQUENCE.get();
        if (sequence == this.sequence()) {
            log.debug("跳过事件序号保存，序号未变更 ({})", sequence);
            return this;
        }
        AppCredential updated = selfUpdate(() -> new AppCredential(this.appId, this.appSecret, this.token(), this.expire(), this.session(), sequence));
        log.debug("已保存 QQ 网关事件序号 ({})", sequence);
        return updated;
    }

    private static AppCredential selfUpdate(Supplier<AppCredential> factory) {
        AppCredential credential = factory.get();
        credential.save();
        return credential;
    }

    public static synchronized AppCredential loadOrCreate() {
        File file = AppPaths.CREDENTIAL_FILE.toFile();

        if (file.exists() && file.isFile()) {
            String str = FileUtil.readUtf8String(file);
            Either<AppCredential, String> config = CodecUtil.decode(CODEC, str);
            config.ifRight(error -> log.warn("QQ 凭据文件 {} 格式无效，使用默认凭据，原因={}", AppPaths.CREDENTIAL_FILE, error));
            config.ifLeft(credential -> {
                log.debug("已读取 QQ 凭据，存在已保存的会话={}", !credential.session().isBlank());
                if (credential.sequence() > 0) {
                    BotCache.SEQUENCE.set(credential.sequence());
                }
            });
            return config.orElse(_ -> DEFAULT);
        }

        String str = CodecUtil.encode(CODEC, DEFAULT).orThrow();
        FileUtil.writeUtf8String(str, file);
        log.debug("已创建 QQ 凭据模板");
        return DEFAULT;
    }

    @SneakyThrows
    public void save() {
        synchronized (AppCredential.class) {
            File file = AppPaths.CREDENTIAL_FILE.toFile();
            Path temporary = Files.createTempFile(AppPaths.ROOT, ".qq-credential-", ".tmp");
            try {
                String str = CodecUtil.encode(CODEC, this).orThrow();
                FileUtil.writeUtf8String(str, temporary.toFile());
                Path target = file.toPath();
                try {
                    Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IORuntimeException failure) {
                throw new IOException("写入临时凭据文件失败", failure);
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
    }
}
