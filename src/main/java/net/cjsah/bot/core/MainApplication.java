package net.cjsah.bot.core;

import net.cjsah.bot.core.connection.BotGateway;
import net.cjsah.bot.core.config.AppConfig;
import net.cjsah.bot.core.config.AppCredential;
import net.cjsah.bot.core.event.EventBus;
import net.cjsah.bot.core.event.events.ShutdownRequestedEvent;
import net.cjsah.bot.core.plugin.PluginManager;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

public final class MainApplication {
    private MainApplication() {
    }

    static void main(String[] args) throws Exception {
        AppPaths.initialize();
        AppConfig config = AppConfig.loadOrCreate();
        AppCredential credential = AppCredential.loadOrCreate();
        if (!credential.hasReusableToken()) {
            credential.requireClientCredentials();
        }
        EventBus events = new EventBus();
        CountDownLatch shutdown = new CountDownLatch(1);
        CountDownLatch terminated = new CountDownLatch(1);
        AtomicBoolean requestingShutdown = new AtomicBoolean();
        Thread hook = new Thread(() -> {
            shutdown.countDown();
            try {
                terminated.await();
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
        }, "bot-shutdown");
        Runtime.getRuntime().addShutdownHook(hook);
        try (BotGateway gateway = new BotGateway(events, config);
             PluginManager plugins = new PluginManager(events, gateway,
                 () -> requestShutdown(events, shutdown, requestingShutdown))) {
            try {
                plugins.loadDirectory(AppPaths.PLUGINS_DIR);
                if (shutdown.getCount() != 0) {
                    gateway.start();
                    shutdown.await();
                }
            } finally {
                gateway.close();
            }
        } finally {
            terminated.countDown();
            try {
                Runtime.getRuntime().removeShutdownHook(hook);
            } catch (IllegalStateException ignored) {
                // The JVM is already running the hook.
            }
        }
    }

    private static boolean requestShutdown(EventBus events, CountDownLatch shutdown, AtomicBoolean requesting) {
        if (shutdown.getCount() == 0 || !requesting.compareAndSet(false, true)) {
            return false;
        }
        try {
            if (events.publish(new ShutdownRequestedEvent()).isCanceled()) {
                return false;
            }
            shutdown.countDown();
            return true;
        } finally {
            requesting.set(false);
        }
    }
}
