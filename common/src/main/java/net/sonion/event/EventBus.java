package net.sonion.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.sonion.Module;

/** Client-thread only. Listeners are added while modules are constructed. */
public final class EventBus {
    private record Listener(Module owner, Consumer<Object> handler) {}

    private final Map<Class<?>, List<Listener>> listeners = new HashMap<>();

    public <E> void subscribe(Class<E> type, Module owner, Consumer<E> handler) {
        listeners.computeIfAbsent(type, k -> new ArrayList<>())
                .add(new Listener(owner, event -> handler.accept(type.cast(event))));
    }

    public <E> E post(E event) {
        for (Listener listener : listeners.getOrDefault(event.getClass(), List.of())) {
            if (!listener.owner.enabled) continue;
            try {
                listener.handler.accept(event);
            } catch (Exception e) {
                listener.owner.fail(e);
            }
        }
        return event;
    }
}
