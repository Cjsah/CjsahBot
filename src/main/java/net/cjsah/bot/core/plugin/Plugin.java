package net.cjsah.bot.core.plugin;

public interface Plugin {
    void load(PluginContext context) throws Exception;

    default void unload() throws Exception {
    }
}
