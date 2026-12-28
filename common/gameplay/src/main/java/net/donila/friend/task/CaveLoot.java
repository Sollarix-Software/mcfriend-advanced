package net.donila.friend.task;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.McFriend;
import net.donila.friend.talk.Lines;
import net.donila.friend.talk.Remark;

/** Keep a player's dropped ore separate from ore the companion mined. */
abstract class CaveLoot<W,P,D,U,I> {
    abstract long time(W level);
    abstract boolean below(W level, BoryaEntity who);
    abstract boolean surface(W level, U player);
    abstract U owner(BoryaEntity who, double range);
    abstract UUID id(D drop);
    abstract boolean alive(D drop);
    abstract boolean lying(D drop);
    abstract boolean visible(W level, BoryaEntity who, D drop);
    abstract double ownerDistance(D drop, U player);
    abstract double squared(D drop, BoryaEntity who);
    abstract double dx(D drop, P pos);
    abstract double dz(D drop, P pos);
    abstract double dy(D drop, P pos);
    abstract Iterable<D> drops(W level, BoryaEntity who);
    abstract String key(I item);
    abstract I readItem(String key);
    abstract int handOver(BoryaEntity who, U player, I item, int count);

    private static final class Dug<P> {
        final P pos;
        final long tick;
        Dug(P pos, long tick) { this.pos = pos; this.tick = tick; }
    }

    private final List<Dug<P>> sources = new ArrayList<>();
    private final Set<UUID> blocked = new HashSet<>();
    private final Map<I, Integer> owed = new LinkedHashMap<>();
    private long surfaced = -1;
    private D nearest;

    void cannotReach(D drop) {
        if (blocked.size() > 64) blocked.clear();
        blocked.add(id(drop));
    }

    void mined(P where, long now) {
        sources.add(new Dug<>(where, now));
        while (sources.size() > 64) sources.remove(0);
    }

    D target() { return nearest != null && alive(nearest) ? nearest : null; }

    private boolean nearSource(D item) {
        for (Dug<P> source : sources) {
            double x = dx(item, source.pos), y = dy(item, source.pos), z = dz(item, source.pos);
            if (x * x + z * z <= 6.25 && y >= -3.0 && y <= 1.5) return true;
        }
        return false;
    }

    void search(W level, BoryaEntity who) {
        long now = time(level);
        sources.removeIf(source -> now - source.tick > 6000L);
        nearest = null;
        if (sources.isEmpty() || !Underground.free(who) || !below(level, who)) return;
        U player = owner(who, 16.0);
        if (player == null) return;
        for (D item : drops(level, who)) {
            if (ownerDistance(item, player) < 10.0 || blocked.contains(id(item)) || !lying(item)) continue;
            if (nearSource(item) && visible(level, who, item)
                    && (nearest == null || squared(item, who) < squared(nearest, who))) nearest = item;
        }
    }

    void pickedUp(BoryaEntity who, I item, int count, String name) {
        if (!(who.tasks().current() instanceof PicksUpOre)) return;
        owed.merge(item, count, Integer::sum);
        McFriend.LOGGER.info("Боря: под землёй — подобрал твою руду: {} ×{}, отдам на выходе", name, count);
    }

    int amount(I item) { return owed.getOrDefault(item, 0); }
    boolean any() { return !owed.isEmpty(); }

    void track(W level, BoryaEntity who) {
        U player = any() ? owner(who, 64.0) : null;
        if (player == null || !surface(level, player)) surfaced = -1L;
        else if (surfaced < 0) surfaced = time(level);
    }

    boolean ready(BoryaEntity who) {
        return any() && surfaced >= 0 && ErrandWorld.time(who) - surfaced >= 40L && owner(who, 64.0) != null;
    }

    int give(BoryaEntity who, U player) {
        int total = 0;
        for (Map.Entry<I, Integer> entry : owed.entrySet()) {
            int left = entry.getValue();
            while (left > 0) {
                int moved = handOver(who, player, entry.getKey(), left);
                if (moved <= 0) break;
                left -= moved;
                total += moved;
            }
        }
        owed.clear();
        surfaced = -1L;
        if (total > 0) {
            Remark.say2(who, Lines.MINE_GIVING, who.underGround());
            McFriend.LOGGER.info("Боря: вышли наверх — отдал тебе руду, что подобрал за тобой: {} шт.", total);
        }
        return total;
    }

    void save(CompanionTag data) {
        List<CompanionTag> rows = new ArrayList<>();
        for (Map.Entry<I, Integer> item : owed.entrySet()) {
            CompanionTag row = new CompanionTag();
            row.putString("id", key(item.getKey()));
            row.putInt("n", item.getValue());
            rows.add(row);
        }
        data.putChildren("ШахтаТвояРуда", rows);
    }

    void load(CompanionTag data) {
        owed.clear();
        for (CompanionTag row : data.children("ШахтаТвояРуда")) {
            int count = row.getInt("n");
            I item = readItem(row.getString("id"));
            if (item != null && count > 0) owed.merge(item, count, Integer::sum);
        }
    }
}
