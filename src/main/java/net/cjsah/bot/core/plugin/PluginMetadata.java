package net.cjsah.bot.core.plugin;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.cjsah.bot.core.AppPaths;
import net.cjsah.bot.core.util.ExtraCodecs;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

public record PluginMetadata(String id, String version, String name, String desc, List<Author> authors,
                             String entrypoint, List<String> libs, JsonElement extra) {
    private static final Pattern VALID_ID = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");
    private static final Codec<PluginMetadata> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("id").forGetter(PluginMetadata::id),
        Codec.STRING.fieldOf("version").forGetter(PluginMetadata::version),
        Codec.STRING.fieldOf("name").forGetter(PluginMetadata::name),
        Codec.STRING.optionalFieldOf("desc", "").forGetter(PluginMetadata::desc),
        Author.CODEC.listOf().optionalFieldOf("authors", List.of()).forGetter(PluginMetadata::authors),
        Codec.STRING.fieldOf("entrypoint").forGetter(PluginMetadata::entrypoint),
        Codec.STRING.listOf().optionalFieldOf("libs", List.of()).forGetter(PluginMetadata::libs),
        ExtraCodecs.JSON.optionalFieldOf("extra", JsonNull.INSTANCE).forGetter(PluginMetadata::extra)
    ).apply(instance, PluginMetadata::new));

    public PluginMetadata {
        if (!VALID_ID.matcher(id).matches() || version.isBlank() || name.isBlank() || entrypoint.isBlank()) {
            throw new IllegalArgumentException("插件 id、version、name 或 entrypoint 无效");
        }
        authors = List.copyOf(authors);
        libs = List.copyOf(libs);
        extra = extra.deepCopy();
    }

    @Override
    public JsonElement extra() {
        return this.extra.deepCopy();
    }

    static PluginMetadata read(Path path) throws IOException {
        try (JarFile jar = new JarFile(path.toFile())) {
            var entry = jar.getJarEntry(AppPaths.PLUGIN_METADATA_ENTRY);
            if (entry == null || entry.isDirectory()) {
                throw new IOException("JAR 中缺少 " + AppPaths.PLUGIN_METADATA_ENTRY);
            }
            try (var reader = new InputStreamReader(jar.getInputStream(entry), StandardCharsets.UTF_8)) {
                return CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow(IllegalArgumentException::new);
            }
        }
    }

    public record Author(String name, Optional<String> url) {
        private static final Codec<Author> OBJECT = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("name").forGetter(Author::name),
            Codec.STRING.optionalFieldOf("url").forGetter(Author::url)
        ).apply(instance, Author::new));
        private static final Codec<Author> CODEC = Codec.either(Codec.STRING, OBJECT).xmap(
            value -> value.map(name -> new Author(name, Optional.empty()), author -> author),
            author -> author.url().isEmpty() ? Either.left(author.name()) : Either.right(author));
    }
}
