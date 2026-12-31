package net.donila.friend.entity;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Authority belongs to the world, not to the current player near a base or temporary camp. */
public final class SharedHousehold {
    private UUID manager;
    private boolean initialized;
    private final Map<UUID, String> trusted = new LinkedHashMap<>();
    private UUID offer;
    private long expires;

    public UUID manager() { return manager; }
    public boolean initialized() { return initialized; }
    public boolean manager(UUID player) { return player != null && player.equals(manager); }
    public boolean orders(UUID player) { return manager(player) || player != null && trusted.containsKey(player); }
    public Map<UUID, String> trusted() { return Collections.unmodifiableMap(trusted); }

    /** Import the previously saved primary home once, even if it has no owner. */
    public boolean initialize(UUID previous) {
        if (initialized) return false;
        initialized = true;
        manager = previous;
        return true;
    }

    public boolean claim(UUID player) {
        if (player == null || manager != null) return false;
        initialize(null);
        manager = player;
        return true;
    }

    public boolean trust(UUID actor, UUID target, String name) {
        if (!manager(actor) || target == null || name == null || manager(target) || trusted.containsKey(target)) return false;
        trusted.put(target, name);
        return true;
    }

    public boolean revoke(UUID actor, UUID target) {
        return manager(actor) && trusted.remove(target) != null;
    }

    public boolean offer(UUID actor, UUID target, long now) {
        if (!manager(actor) || target == null || manager(target)) return false;
        offer = target;
        expires = now + 1200;
        return true;
    }

    public boolean pending(UUID actor, long now) {
        return actor != null && actor.equals(offer) && now < expires;
    }

    public boolean answer(UUID actor, long now, boolean accept) {
        if (!pending(actor, now)) return false;
        offer = null;
        return !accept || replace(actor);
    }

    public boolean replace(UUID target) {
        if (target == null || manager(target)) return false;
        initialized = true;
        manager = target;
        trusted.clear();
        offer = null;
        return true;
    }
}
