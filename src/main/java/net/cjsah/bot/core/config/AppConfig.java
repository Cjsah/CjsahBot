package net.cjsah.bot.core.config;

import cn.hutool.core.io.FileUtil;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.AppPaths;
import net.cjsah.bot.core.qq.Intents;
import net.cjsah.bot.core.util.CodecUtil;

import java.io.File;
import java.nio.file.Path;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

@Slf4j
public record AppConfig(Map<Intents, Boolean> intents) {
    private static final Path CONFIG_FILE = AppPaths.pluginDataDirectory("bot").resolve("config.json");

    private static final AppConfig DEFAULT = new AppConfig(Map.of());

    private static final Codec<AppConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.unboundedMap(CodecUtil.fromEnumName(Intents.class), Codec.BOOL)
            .optionalFieldOf("intents", Map.of())
            .forGetter(AppConfig::intents)
    ).apply(instance, AppConfig::new));

    public AppConfig {
        EnumMap<Intents, Boolean> settings = new EnumMap<>(Intents.class);
        for (Intents intent : Intents.values()) {
            settings.put(intent, Objects.requireNonNull(intents.getOrDefault(intent, intent == Intents.GROUP_AND_C2C_EVENT)));
        }
        intents = Collections.unmodifiableMap(settings);
    }

    public int intentsMask() {
        int mask = 0;
        for (Map.Entry<Intents, Boolean> entry : this.intents.entrySet()) {
            if (entry.getValue()) {
                mask |= entry.getKey().mask();
            }
        }
        return mask;
    }

    public static synchronized AppConfig loadOrCreate() {
        File file = CONFIG_FILE.toFile();

        if (file.exists() && file.isFile()) {
            String json = FileUtil.readUtf8String(file);
            Either<AppConfig, String> config = CodecUtil.decode(CODEC, json);
            config.ifRight(error -> log.warn("无法读取机器人配置 {}，使用默认配置: {}", CONFIG_FILE, error));
            return config.orElse(_ -> DEFAULT);
        }

        String json = CodecUtil.encode(CODEC, DEFAULT).orThrow();
        FileUtil.writeUtf8String(json, file);
        return DEFAULT;
    }
}
