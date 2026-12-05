package net.cjsah.bot.core.plugin;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.jar.JarFile;

final class PluginClassLoader extends URLClassLoader {
    private static final String LIBS_PREFIX = "META-INF/libs/";

    private final List<Path> temporaryPaths = new ArrayList<>();

    private PluginClassLoader(String name, URL pluginUrl) {
        super(name, new URL[]{pluginUrl}, Plugin.class.getClassLoader());
    }

    static PluginClassLoader open(Path pluginJar, PluginMetadata metadata) throws IOException {
        PluginClassLoader loader = new PluginClassLoader(metadata.id(), pluginJar.toUri().toURL());
        if (metadata.libs().isEmpty()) {
            return loader;
        }
        try (JarFile jar = new JarFile(pluginJar.toFile())) {
            loader.loadLibraries(jar, metadata.libs());
            return loader;
        } catch (IOException | RuntimeException | Error failure) {
            try {
                loader.close();
            } catch (IOException closeFailure) {
                failure.addSuppressed(closeFailure);
            }
            throw failure;
        }
    }

    private void loadLibraries(JarFile jar, List<String> libraries) throws IOException {
        Path directory = Files.createTempDirectory("cjsahbot-plugin-" + this.getName() + "-");
        this.temporaryPaths.add(directory);
        for (String name : new LinkedHashSet<>(libraries)) {
            if (!name.toLowerCase(Locale.ROOT).endsWith(".jar") || name.contains("/")
                || name.contains("\\") || name.contains(":")) {
                throw new IOException("插件依赖必须是 JAR 文件名: " + name);
            }
            String entryName = LIBS_PREFIX + name;
            var entry = jar.getJarEntry(entryName);
            if (entry == null || entry.isDirectory()) {
                throw new IOException("插件 JAR 中缺少依赖: " + entryName);
            }

            // 生成独立文件名，避免归档条目名受宿主文件系统限制。
            Path library = Files.createTempFile(directory, "lib-", ".jar");
            this.temporaryPaths.add(library);
            try (var input = jar.getInputStream(entry)) {
                Files.copy(input, library, StandardCopyOption.REPLACE_EXISTING);
            }
            try (JarFile ignored = new JarFile(library.toFile())) {
                this.addURL(library.toUri().toURL());
            } catch (IOException failure) {
                throw new IOException("无法读取插件依赖: " + entryName, failure);
            }
        }
    }

    @Override
    public void close() throws IOException {
        IOException failure = null;
        try {
            super.close();
        } catch (IOException closeFailure) {
            failure = closeFailure;
        }
        for (Path path : this.temporaryPaths.reversed()) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException deleteFailure) {
                if (failure == null) {
                    failure = deleteFailure;
                } else {
                    failure.addSuppressed(deleteFailure);
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}
