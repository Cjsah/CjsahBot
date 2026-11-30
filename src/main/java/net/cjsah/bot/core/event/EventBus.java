package net.cjsah.bot.core.event;

import lombok.extern.slf4j.Slf4j;
import net.cjsah.bot.core.event.events.BotDispatchEvent;
import net.cjsah.bot.core.qq.OpEvent;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

@Slf4j
public final class EventBus {

    private final List<Handler<?>> handlers = new CopyOnWriteArrayList<>();

    @FunctionalInterface
    public interface Subscription extends AutoCloseable {
        @Override
        void close();
    }

    public <E extends Event> Subscription subscribe(Class<E> type, Consumer<? super E> listener) {
        Handler<E> handler = new Handler<>(Objects.requireNonNull(type), Objects.requireNonNull(listener));
        this.handlers.add(handler);
        return () -> this.handlers.remove(handler);
    }

    /** 订阅指定类型的 QQ 网关分发事件。 */
    public Subscription subscribeDispatch(OpEvent type, Consumer<BotDispatchEvent<?>> listener) {
        Objects.requireNonNull(type);
        Objects.requireNonNull(listener);
        return this.subscribe(BotDispatchEvent.class, event -> {
            if (((BotDispatchEvent<?>) event).data().event() == type) {
                listener.accept(event);
            }
        });
    }

    public Subscription register(Object listener) {
        return register(listener, Runnable::run);
    }

    /** Decorates annotated callbacks with the owner's execution scope. */
    public Subscription register(Object listener, Consumer<Runnable> scope) {
        Objects.requireNonNull(listener);
        Objects.requireNonNull(scope);
        List<Method> methods = Arrays.stream(listener.getClass().getDeclaredMethods())
            .filter(method -> method.isAnnotationPresent(SubscribeEvent.class))
            .filter(method -> !method.isBridge() && !method.isSynthetic())
            .sorted(Comparator.comparing(Method::toGenericString))
            .toList();
        for (Method method : methods) {
            if (method.getParameterCount() != 1 || !Event.class.isAssignableFrom(method.getParameterTypes()[0])
                || method.getReturnType() != void.class || !method.trySetAccessible()) {
                throw new IllegalArgumentException("Invalid @SubscribeEvent method: " + method);
            }
        }
        List<Subscription> subscriptions = new ArrayList<>(methods.size());
        for (Method method : methods) {
            Class<? extends Event> type = method.getParameterTypes()[0].asSubclass(Event.class);
            Object target = Modifier.isStatic(method.getModifiers()) ? null : listener;
            subscriptions.add(subscribe(type, event -> scope.accept(() -> invoke(method, target, event))));
        }
        return () -> subscriptions.forEach(Subscription::close);
    }

    /** Publishes in registration order on the calling thread, including cancelable events. */
    public <E extends Event> E publish(E event) {
        Objects.requireNonNull(event);
        for (Handler<?> handler : this.handlers) {
            try {
                handler.accept(event);
            } catch (VirtualMachineError fatal) {
                throw fatal;
            } catch (Throwable failure) {
                log.error("Event listener failed for {}", event.getClass().getSimpleName(), failure);
            }
        }
        return event;
    }

    private static void invoke(Method method, Object listener, Event event) {
        try {
            method.invoke(listener, event);
        } catch (InvocationTargetException failure) {
            switch (failure.getCause()) {
                case RuntimeException cause -> throw cause;
                case Error cause -> throw cause;
                case Throwable cause -> throw new IllegalStateException(cause);
            }
        } catch (IllegalAccessException failure) {
            throw new IllegalStateException(failure);
        }
    }

    private static final class Handler<E extends Event> {
        private final Class<E> type;
        private final Consumer<? super E> listener;

        private Handler(Class<E> type, Consumer<? super E> listener) {
            this.type = type;
            this.listener = listener;
        }

        private void accept(Event event) {
            if (this.type.isInstance(event)) {
                this.listener.accept(this.type.cast(event));
            }
        }
    }
}
