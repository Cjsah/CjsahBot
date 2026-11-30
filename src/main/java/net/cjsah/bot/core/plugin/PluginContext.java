package net.cjsah.bot.core.plugin;

import net.cjsah.bot.core.command.CommandDispatcher;
import net.cjsah.bot.core.connection.BotGateway;
import net.cjsah.bot.core.event.Event;
import net.cjsah.bot.core.event.EventBus;
import net.cjsah.bot.core.event.EventBus.Subscription;
import net.cjsah.bot.core.event.events.BotDispatchEvent;
import net.cjsah.bot.core.plugin.registry.PluginCommandRegistry;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class PluginContext {
    private static final ScopedValue<Boolean> IN_PLUGIN = ScopedValue.newInstance();

    private final PluginMetadata metadata;
    private final Path dataDirectory;
    private final EventBus events;
    private final PluginCommandRegistry commands;
    private final BotGateway gateway;
    private final BooleanSupplier requestShutdown;
    private final ClassLoader loader;
    private final ScheduledThreadPoolExecutor tasks;
    private final List<Subscription> subscriptions = new ArrayList<>();
    private final Object lock = new Object();
    private boolean closed;
    private boolean active;
    private int runningCallbacks;

    PluginContext(PluginMetadata metadata, Path dataDirectory, EventBus events, CommandDispatcher commands,
                  BotGateway gateway, BooleanSupplier requestShutdown, ClassLoader loader) {
        this.metadata = metadata;
        this.dataDirectory = dataDirectory;
        this.events = events;
        this.commands = new PluginCommandRegistry(commands, metadata);
        this.gateway = gateway;
        this.requestShutdown = requestShutdown;
        this.loader = loader;
        this.tasks = new ScheduledThreadPoolExecutor(1, Thread.ofVirtual().name("plugin-" + metadata.id()).factory());
        this.tasks.setRemoveOnCancelPolicy(true);
    }

    public PluginMetadata metadata() {
        return this.metadata;
    }

    public PluginCommandRegistry commands() {
        return this.commands;
    }

    public Path dataDirectory() {
        return this.dataDirectory;
    }

    public <E extends Event> Subscription subscribe(Class<E> type, Consumer<? super E> listener) {
        Objects.requireNonNull(listener);
        return track(() -> this.events.subscribe(type, event -> runCallback(() -> listener.accept(event), true)));
    }

    public Subscription subscribe(String eventType, Consumer<? super BotDispatchEvent<?>> listener) {
        Objects.requireNonNull(eventType);
        Objects.requireNonNull(listener);
        return this.subscribe(BotDispatchEvent.class, event -> {
            BotDispatchEvent<?> dispatchEvent = event;
            if (dispatchEvent.data().event().eventId().equals(eventType)) {
                listener.accept(dispatchEvent);
            }
        });
    }

    public Subscription register(Object listener) {
        return track(() -> this.events.register(listener, task -> runCallback(task, true)));
    }

    public <E extends Event> E publish(E event) {
        synchronized (this.lock) {
            checkOpen();
        }
        return this.events.publish(event);
    }

    public boolean requestReconnect() {
        synchronized (this.lock) {
            checkOpen();
        }
        return this.gateway.requestReconnect();
    }

    public boolean requestShutdown() {
        synchronized (this.lock) {
            checkOpen();
        }
        return this.requestShutdown.getAsBoolean();
    }

    public ScheduledFuture<?> schedule(Runnable task, long delay, TimeUnit unit) {
        Objects.requireNonNull(task);
        return this.tasks.schedule(() -> runCallback(task, false), delay, unit);
    }

    public ScheduledFuture<?> scheduleAtFixedRate(Runnable task, long initialDelay, long period, TimeUnit unit) {
        Objects.requireNonNull(task);
        return this.tasks.scheduleAtFixedRate(() -> runCallback(task, false), initialDelay, period, unit);
    }

    private Subscription track(Supplier<Subscription> register) {
        synchronized (this.lock) {
            checkOpen();
            Subscription subscription = register.get();
            this.subscriptions.add(subscription);
            return () -> {
                synchronized (this.lock) {
                    if (this.subscriptions.remove(subscription)) {
                        subscription.close();
                    }
                }
            };
        }
    }

    private void checkOpen() {
        if (this.closed) {
            throw new RejectedExecutionException("插件已卸载: " + this.metadata.id());
        }
    }

    private void runCallback(Runnable task, boolean requireActive) {
        if (!this.enterCallback(requireActive)) {
            return;
        }
        try {
            this.inScope(() -> {
                task.run();
                return null;
            });
        } finally {
            this.leaveCallback();
        }
    }

    private boolean enterCallback(boolean requireActive) {
        synchronized (this.lock) {
            if (this.closed || (requireActive && !this.active)) {
                return false;
            }
            this.runningCallbacks++;
            return true;
        }
    }

    private void leaveCallback() {
        synchronized (this.lock) {
            if (--this.runningCallbacks == 0) {
                this.lock.notifyAll();
            }
        }
    }

    void activate() {
        synchronized (this.lock) {
            this.active = true;
        }
    }

    void deactivate() {
        boolean interrupted = false;
        synchronized (this.lock) {
            this.closed = true;
            this.subscriptions.forEach(Subscription::close);
            this.subscriptions.clear();
            for (Runnable task : this.tasks.shutdownNow()) {
                if (task instanceof ScheduledFuture<?> future) {
                    future.cancel(false);
                }
            }
            while (this.runningCallbacks != 0) {
                try {
                    this.lock.wait();
                } catch (InterruptedException ignored) {
                    interrupted = true;
                }
            }
        }
        this.commands.close();
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    <T, X extends Throwable> T inScope(ScopedValue.CallableOp<T, X> task) throws X {
        Thread thread = Thread.currentThread();
        ClassLoader previous = thread.getContextClassLoader();
        thread.setContextClassLoader(this.loader);
        try {
            return ScopedValue.where(IN_PLUGIN, true).call(task);
        } finally {
            thread.setContextClassLoader(previous);
        }
    }

    static void checkLifecycleCaller() {
        if (IN_PLUGIN.isBound()) {
            throw new IllegalStateException("不能在插件回调中加载或卸载插件");
        }
    }
}
