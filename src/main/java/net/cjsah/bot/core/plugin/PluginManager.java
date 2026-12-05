package net.cjsah.bot.core.plugin;

import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.AppPaths;
import net.cjsah.bot.core.command.CommandDispatcher;
import net.cjsah.bot.core.connection.BotGateway;
import net.cjsah.bot.core.event.EventBus;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BooleanSupplier;

@Slf4j
public final class PluginManager implements AutoCloseable {

    private final EventBus events;
    private final CommandDispatcher commands;
    private final BotGateway gateway;
    private final BooleanSupplier requestShutdown;
    private final Object lifecycleLock = new Object();
    private final LinkedHashMap<String, LoadedPlugin> plugins = new LinkedHashMap<>();
    private volatile List<PluginMetadata> loaded = List.of();
    private boolean closed;

    public PluginManager(EventBus events, BotGateway gateway, BooleanSupplier requestShutdown) throws Exception {
        PluginContext.checkLifecycleCaller();
        this.events = Objects.requireNonNull(events);
        this.commands = new CommandDispatcher(this.events);
        this.gateway = Objects.requireNonNull(gateway);
        this.requestShutdown = Objects.requireNonNull(requestShutdown);

        CorePlugin core = new CorePlugin(this.commands);
        PluginMetadata metadata = CorePlugin.METADATA;
        Path dataDirectory = Files.createDirectories(AppPaths.pluginDataDirectory(metadata.id()));
        PluginContext context = new PluginContext(metadata, dataDirectory, this.events, this.commands, this.gateway,
            this.requestShutdown, CorePlugin.class.getClassLoader());
        try {
            this.registerAndLoad(core, context, null);
        } catch (Exception | Error failure) {
            dispose(core, context, null);
            throw failure;
        }
    }

    public List<PluginMetadata> loadDirectory(Path directory) throws IOException {
        PluginContext.checkLifecycleCaller();
        Files.createDirectories(directory);
        List<Path> jars;
        try (var entries = Files.list(directory)) {
            jars = entries.filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".jar"))
                .sorted().toList();
        }
        log.debug("插件目录扫描完成，发现 {} 个 JAR", jars.size());
        for (Path jar : jars) {
            try {
                this.load(jar);
            } catch (VirtualMachineError fatal) {
                throw fatal;
            } catch (Throwable failure) {
                log.error("插件加载失败: {}", jar.getFileName(), failure);
            }
        }
        return this.plugins();
    }

    public PluginMetadata load(Path jar) throws Exception {
        PluginContext.checkLifecycleCaller();
        synchronized (this.lifecycleLock) {
            if (this.closed) {
                throw new IllegalStateException("插件管理器已关闭");
            }
            log.debug("开始读取插件元数据，JAR={}", jar.getFileName());
            PluginMetadata metadata = PluginMetadata.read(jar);
            if (this.plugins.containsKey(metadata.id())) {
                throw new IllegalArgumentException("插件 id 重复: " + metadata.id());
            }
            Path dataDirectory = Files.createDirectories(AppPaths.pluginDataDirectory(metadata.id()));
            PluginClassLoader loader = PluginClassLoader.open(jar, metadata);
            PluginContext context = null;
            Plugin instance = null;
            try {
                context = new PluginContext(metadata, dataDirectory, this.events, this.commands, this.gateway,
                    this.requestShutdown, loader);
                instance = context.inScope(() -> {
                    Class<? extends Plugin> entry = Class.forName(metadata.entrypoint(), false, loader).asSubclass(Plugin.class);
                    if (entry.getClassLoader() != loader) {
                        throw new IllegalArgumentException("插件入口类必须由插件自身提供");
                    }
                    return entry.getConstructor().newInstance();
                });
                this.registerAndLoad(instance, context, loader);
                return metadata;
            } catch (Exception | Error failure) {
                dispose(instance, context, loader);
                throw failure;
            }
        }
    }

    public boolean unload(String id) {
        PluginContext.checkLifecycleCaller();
        synchronized (this.lifecycleLock) {
            return !CorePlugin.ID.equals(id) && this.unloadPlugin(id);
        }
    }

    public List<PluginMetadata> plugins() {
        return this.loaded;
    }

    private void registerAndLoad(Plugin plugin, PluginContext context, PluginClassLoader ownedLoader) throws Exception {
        PluginMetadata metadata = context.metadata();
        context.register(plugin);
        context.inScope(() -> {
            log.debug("执行插件加载回调，插件={}，入口={}", metadata.id(), metadata.entrypoint());
            plugin.load(context);
            return null;
        });
        this.plugins.put(metadata.id(), new LoadedPlugin(plugin, context, ownedLoader));
        this.updateSnapshot();
        context.activate();
        log.info("插件已加载: {} {}", metadata.id(), metadata.version());
    }

    private boolean unloadPlugin(String id) {
        LoadedPlugin plugin = this.plugins.remove(id);
        if (plugin == null) {
            return false;
        }
        this.updateSnapshot();
        dispose(plugin.instance(), plugin.context(), plugin.ownedLoader());
        log.info("插件已卸载: {}", id);
        return true;
    }

    private void updateSnapshot() {
        this.loaded = this.plugins.values().stream().map(plugin -> plugin.context().metadata()).toList();
    }

    private static void dispose(Plugin instance, PluginContext context, PluginClassLoader ownedLoader) {
        try {
            if (context == null) {
                return;
            }
            context.deactivate();
            if (instance != null) {
                context.inScope(() -> {
                    log.debug("执行插件卸载回调，插件={}", context.metadata().id());
                    instance.unload();
                    return null;
                });
            }
        } catch (VirtualMachineError fatal) {
            throw fatal;
        } catch (Throwable failure) {
            log.error("插件卸载回调失败: {}", context.metadata().id(), failure);
        } finally {
            if (ownedLoader != null) {
                try {
                    ownedLoader.close();
                } catch (IOException failure) {
                    log.warn("关闭插件类加载器失败: {}", ownedLoader.getName(), failure);
                }
            }
        }
    }

    @Override
    public void close() {
        PluginContext.checkLifecycleCaller();
        synchronized (this.lifecycleLock) {
            if (this.closed) {
                return;
            }
            this.closed = true;
            while (!this.plugins.isEmpty()) {
                this.unloadPlugin(this.plugins.lastEntry().getKey());
            }
        }
    }

    private record LoadedPlugin(Plugin instance, PluginContext context, PluginClassLoader ownedLoader) {
    }
}

