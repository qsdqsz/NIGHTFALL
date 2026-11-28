package net.nightfall.client.event;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class EventBus {
	private final Map<Class<? extends Event>, List<ListenerEntry<?>>> listeners = new ConcurrentHashMap<>();

	public <T extends Event> void subscribe(Class<T> eventClass, Object owner, Consumer<T> listener) {
		listeners.computeIfAbsent(eventClass, k -> new CopyOnWriteArrayList<>())
			.add(new ListenerEntry<>(owner, listener));
	}

	public void unsubscribeOwner(Object owner) {
		for (List<ListenerEntry<?>> list : listeners.values()) {
			list.removeIf(entry -> entry.owner == owner);
		}
	}

	@SuppressWarnings("unchecked")
	public <T extends Event> T post(T event) {
		List<ListenerEntry<?>> list = listeners.get(event.getClass());
		if (list == null || list.isEmpty()) {
			return event;
		}
		for (ListenerEntry<?> entry : list) {
			((Consumer<T>) entry.listener).accept(event);
		}
		return event;
	}

	private record ListenerEntry<T extends Event>(Object owner, Consumer<T> listener) {}
}
