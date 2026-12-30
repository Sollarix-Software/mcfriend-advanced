package net.donila.friend.entity;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/** Server FIFO of requests, never player objects, materials or reservations. */
public final class ErrandQueue {
    private static final int CAPACITY = 3;
    private final Map<UUID, String> waiting = new LinkedHashMap<>();

    public boolean available(UUID player) {
        return player != null && waiting.size() < CAPACITY && !waiting.containsKey(player);
    }

    public boolean offer(UUID player, String action) {
        if (!available(player) || action == null || action.isEmpty()) return false;
        waiting.put(player, action);
        return true;
    }

    public boolean remove(UUID player) { return waiting.remove(player) != null; }
    public boolean empty() { return waiting.isEmpty(); }
    public void retain(Predicate<UUID> eligible) { waiting.keySet().removeIf(id -> !eligible.test(id)); }
    public void visit(BiConsumer<UUID, String> action) { waiting.forEach(action); }

    public void next(BiConsumer<UUID, String> start) {
        if (waiting.isEmpty()) return;
        UUID player = waiting.keySet().iterator().next();
        String action = waiting.remove(player);
        start.accept(player, action);
    }
}
