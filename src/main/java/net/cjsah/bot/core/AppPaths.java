package net.cjsah.bot.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** The bot's runtime files are relative to the process working directory. */
public final class AppPaths {
    public static final Path ROOT = Path.of("").toAbsolutePath().normalize();
    public static final Path CREDENTIAL_FILE = ROOT.resolve("credential.json");
    public static final Path PLUGINS_DIR = ROOT.resolve("plugins");
    public static final Path CONFIG_DIR = ROOT.resolve("config");
    public static final String PLUGIN_METADATA_ENTRY = "plugin.json";

    private AppPaths() {
    }

    public static void initialize() throws IOException {
        Files.createDirectories(PLUGINS_DIR);
        Files.createDirectories(CONFIG_DIR);
    }

    public static Path pluginDataDirectory(String pluginId) {
        return CONFIG_DIR.resolve(pluginId).normalize();
    }
}
