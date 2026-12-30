package net.donila.friend.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.donila.friend.meter.Meter;
import net.donila.friend.nodes.built.Belts;

/** One history per companion. Never retain player entities across visits. */
public final class PlayerRelations {
    private static final long GIFT_INTERVAL = 20 * 60L;
    private static final long AWAY = 20 * 30L;
    private static final long GREETING_WINDOW = 20 * 25L;
    private final Map<UUID, Entry> players = new HashMap<>();

    public static Meter neutral() {
        return new Meter("отношения", 0, 10, 5, 0, Belts.of("отношения"));
    }

    static final class Entry {
        final Meter trust = neutral();
        long lastSeen = -1;
        long nextGift;
        // A pending greeting belongs to this visit only.
        long greetUntil = -1;
        boolean first;
    }

    private Entry entry(UUID player) {
        return players.computeIfAbsent(player, ignored -> new Entry());
    }

    /** Looking up a player for a potential task does not count as meeting them. */
    public Meter trust(UUID player) {
        Entry entry = players.get(player);
        return entry == null ? neutral() : entry.trust;
    }

    public boolean knows(UUID player) {
        return players.containsKey(player);
    }

    public boolean friend(UUID player) {
        Entry entry = players.get(player);
        return entry != null && entry.trust.level() >= 3;
    }

    public boolean avoids(UUID player) {
        Entry entry = players.get(player);
        return entry != null && entry.trust.level() <= 1;
    }

    public String descriptionKey(UUID player) {
        Entry entry = players.get(player);
        return entry == null ? "mcfriend.relation.unknown" : mood(entry, false).key;
    }

    public String scoreText(UUID player) {
        return Double.toString(trust(player).value());
    }

    public void gift(UUID player, boolean food, long now) {
        reward(player, food ? 1 : 0.5, now);
    }

    public void response(UUID player, double delta, boolean gift, long now) {
        if (gift && delta > 0) reward(player, delta, now);
        else entry(player).trust.add(delta);
    }

    private void reward(UUID player, double points, long now) {
        Entry entry = entry(player);
        if (now < entry.nextGift) return;
        entry.nextGift = now + GIFT_INTERVAL;
        entry.trust.add(points);
    }

    public void rescued(UUID player) {
        entry(player).trust.add(3);
    }

    public void apologized(UUID player) {
        entry(player).trust.add(0.5);
    }

    void hit(UUID player, long now) {
        Entry entry = entry(player);
        entry.lastSeen = now;
        entry.greetUntil = -1;
        entry.trust.add(-1);
    }

    int hitThreshold(UUID player, int normal) {
        double score = entry(player).trust.value();
        return score >= 8 ? normal + 1 : score <= 2 ? normal - 1 : normal;
    }

    enum Greeting {
        FIRST("first"), KNOWN("known"), WARM("warm"),
        CLOSE("close"), WARY("wary"), DISTRUST("distrust");

        final String topic, key;
        Greeting(String name) {
            topic = "relation_" + name;
            key = "mcfriend.relation." + name;
        }
    }

    Greeting see(UUID player, long now) {
        boolean first = !players.containsKey(player);
        Entry entry = entry(player);
        if (entry.lastSeen < 0 || now - entry.lastSeen >= AWAY) {
            entry.first = first;
            entry.greetUntil = now + GREETING_WINDOW;
        }
        entry.lastSeen = now;
        if (now > entry.greetUntil) return null;
        return mood(entry, entry.first);
    }

    private static Greeting mood(Entry entry, boolean first) {
        switch (entry.trust.level()) {
            case 0: return Greeting.DISTRUST;
            case 1: return Greeting.WARY;
            case 3: return Greeting.WARM;
            case 4: return Greeting.CLOSE;
            default: return first ? Greeting.FIRST : Greeting.KNOWN;
        }
    }

    void greeted(UUID player) {
        entry(player).greetUntil = -1;
    }

    void forEach(BiConsumer<UUID, Entry> save) {
        players.forEach(save);
    }

    void clear() {
        players.clear();
    }

    void restore(UUID player, double score, long seen, long gift, long now) {
        if (player == null || !Double.isFinite(score)) return;
        Entry entry = new Entry();
        entry.trust.set(score);
        entry.lastSeen = Math.min(now, seen);
        entry.nextGift = Math.min(now + GIFT_INTERVAL, gift);
        players.put(player, entry);
    }
}
