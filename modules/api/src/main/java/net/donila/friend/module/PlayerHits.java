package net.donila.friend.module;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Tracks independent bursts of damage from each player. */
public final class PlayerHits {
    private static final long WINDOW = 20 * 15L;
    private static final long BREAK = 20 * 60L;
    private final Map<UUID, Entry> players = new HashMap<>();

    public int hit(UUID player, long now) {
        return hit(player, now, 3);
    }

    /** A change of trust during a burst must not move its warning or refusal. */
    public int threshold(UUID player, long now, int initial) {
        Entry entry = players.get(player);
        return entry != null && entry.count > 0 && (now - entry.hitAt <= WINDOW || entry.refusesUntil > now)
            ? entry.threshold : initial;
    }

    public int hit(UUID player, long now, int threshold) {
        players.values().removeIf(entry -> now - entry.hitAt > WINDOW && entry.refusesUntil <= now);
        Entry entry = players.computeIfAbsent(player, ignored -> new Entry());
        entry.threshold = threshold;
        entry.count = entry.refusesUntil > now ? threshold + 1 : now - entry.hitAt <= WINDOW ? entry.count + 1 : 1;
        entry.hitAt = now;
        if (entry.count >= threshold) entry.refusesUntil = now + BREAK;
        return entry.count;
    }

    public void shortenRefusal(UUID player, long now, double remainShare) {
        Entry entry = players.get(player);
        if (entry == null || entry.refusesUntil <= now) return;
        long left = entry.refusesUntil - now;
        entry.refusesUntil = now + Math.max(1L, Math.round(left * remainShare));
    }

    public void clearRefusal(UUID player) {
        Entry entry = players.get(player);
        if (entry == null) return;
        entry.refusesUntil = 0L;
        entry.count = 0;
    }

    public boolean refuses(UUID player, long now) {
        Entry entry = players.get(player);
        return entry != null && now < entry.refusesUntil;
    }

    public Map<UUID, Long> activeRefusals(long now) {
        Map<UUID, Long> active = new HashMap<>();
        players.forEach((player, entry) -> {
            if (entry.refusesUntil > now) active.put(player, entry.refusesUntil);
        });
        return active;
    }

    public void restore(Map<UUID, Long> active, long now) {
        players.clear();
        active.forEach((player, until) -> {
            if (until <= now) return;
            Entry entry = new Entry();
            entry.refusesUntil = Math.min(until, now + BREAK);
            players.put(player, entry);
        });
    }

    private static final class Entry {
        long hitAt;
        long refusesUntil;
        int count;
        int threshold;
    }
}
