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
        players.values().removeIf(entry -> now - entry.hitAt > WINDOW && entry.refusesUntil <= now);
        Entry entry = players.computeIfAbsent(player, ignored -> new Entry());
        entry.count = entry.refusesUntil > now ? 4 : now - entry.hitAt <= WINDOW ? entry.count + 1 : 1;
        entry.hitAt = now;
        if (entry.count >= 3) entry.refusesUntil = now + BREAK;
        return entry.count;
    }

    public boolean refuses(UUID player, long now) {
        Entry entry = players.get(player);
        return entry != null && now < entry.refusesUntil;
    }

    private static final class Entry {
        long hitAt;
        long refusesUntil;
        int count;
    }
}
