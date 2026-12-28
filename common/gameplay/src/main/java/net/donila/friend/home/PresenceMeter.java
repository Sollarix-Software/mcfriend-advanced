package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap.Entry;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.donila.friend.platform.CompanionTag;

/** Decaying player presence on the saved four-block grid. */
final class PresenceMeter {
    private final Runnable dirty;
    PresenceMeter(Runnable dirty) { this.dirty = dirty; }

    public static final long SEMI = 120000L;
    private static final int NEARBY = 6;
    private static final int CELL = 2;
    private static final double FORGETS = 1.0;
    private final Map<UUID, Long2ObjectOpenHashMap<PiggyBank>> player2 = new HashMap<>();

    static <W,U> void tick(int ticks, Iterable<U> players, Iterable<W> worlds,
            java.util.function.Predicate<U> active, java.util.function.Consumer<U> visit, java.util.function.Consumer<W> prune) {
        if (ticks % 20 != 0) return;
        for (U player : players) if (active.test(player)) visit.accept(player);
        if (ticks % 1200 == 0) for (W world : worlds) prune.accept(world);
    }

    static void visit(Presence data, UUID owner, long position, long now, boolean night) {
        data.meter.stayABit(owner, position, night ? 2.0 : 1.0, now);
    }

    private static long cell(long where) {
        return PackedPosition.asLong(PackedPosition.getX(where) >> 2, PackedPosition.getY(where) >> 2, PackedPosition.getZ(where) >> 2);
    }

    private static double melts(double seconds, long was, long now2) {
        return seconds * Math.pow(0.5, Math.max(0L, now2 - was) / 120000.0);
    }

    public void stayABit(UUID who2, long where, double seconds, long now2) {
        Long2ObjectOpenHashMap<PiggyBank> cells = player2.computeIfAbsent(who2, u -> new Long2ObjectOpenHashMap<>());
        long key = cell(where);
        PiggyBank toward = cells.get(key);
        if (toward == null) {
            toward = new PiggyBank();
            cells.put(key, toward);
        }
        toward.seconds = melts(toward.seconds, toward.tick, now2) + seconds;
        toward.tick = now2;
        dirty.run();
    }

    public double howMany(UUID who2, Zones.Zone zones, int stock, long now2) {
        double sum = 0.0;

        for (java.util.Map.Entry<UUID, Long2ObjectOpenHashMap<PiggyBank>> player : this.player2.entrySet()) {
            if (who2 == null || who2.equals(player.getKey())) {
                ObjectIterator var10 = player.getValue().long2ObjectEntrySet().iterator();

                while (var10.hasNext()) {
                    Entry<PiggyBank> e = (Entry<PiggyBank>)var10.next();
                    long key = e.getLongKey();
                    double cx = (PackedPosition.getX(key) << 2) + 2.0;
                    double cy = (PackedPosition.getY(key) << 2) + 2.0;
                    double cz = (PackedPosition.getZ(key) << 2) + 2.0;
                    if (!(cy < zones.lower() - stock) && !(cy > zones.top() + stock) && HomeGuess.nearby(zones, cx, cz, stock)) {
                        sum += melts(((PiggyBank)e.getValue()).seconds, ((PiggyBank)e.getValue()).tick, now2);
                    }
                }
            }
        }

        return sum;
    }

    public long last(UUID who2, double x, double z, int lower, int top, double radius) {
        Long2ObjectOpenHashMap<PiggyBank> cell2 = this.player2.get(who2);
        long whenName = Long.MIN_VALUE;
        if (cell2 == null) {
            return whenName;
        }

        ObjectIterator var13 = cell2.long2ObjectEntrySet().iterator();

        while (var13.hasNext()) {
            Entry<PiggyBank> e = (Entry<PiggyBank>)var13.next();
            long key = e.getLongKey();
            double cx = (PackedPosition.getX(key) << 2) + 2.0;
            double cy = (PackedPosition.getY(key) << 2) + 2.0;
            double cz = (PackedPosition.getZ(key) << 2) + 2.0;
            if (cy >= lower - radius && cy <= top + radius && Math.hypot(cx - x, cz - z) <= radius) {
                whenName = Math.max(whenName, ((PiggyBank)e.getValue()).tick);
            }
        }

        return whenName;
    }

    public void underPlace(long now2) {
        boolean was = false;

        for (Long2ObjectOpenHashMap<PiggyBank> cell2 : this.player2.values()) {
            was |= cell2.values().removeIf(toward -> melts(toward.seconds, toward.tick, now2) < 1.0);
        }

        this.player2.values().removeIf(Map::isEmpty);
        if (was) {
            dirty.run();
        }
    }

    void write(CompanionTag nbt) {
        java.util.List<CompanionTag> rows = new java.util.ArrayList<>();
        player2.forEach((player, cells) -> {
            int n = cells.size();
            long[] keys = new long[n], ticks = new long[n];
            int[] seconds = new int[n];
            int i = 0;
            for (Entry<PiggyBank> cell : cells.long2ObjectEntrySet()) {
                keys[i] = cell.getLongKey();
                seconds[i] = Float.floatToIntBits((float)cell.getValue().seconds);
                ticks[i++] = cell.getValue().tick;
            }
            CompanionTag row = new CompanionTag();
            row.putUuid("player", player);
            row.putLongArray("cells", keys);
            row.putIntArray("seconds", seconds);
            row.putLongArray("ticks", ticks);
            rows.add(row);
        });
        nbt.putChildren("players", rows);
    }

    void read(CompanionTag nbt) {
        for (CompanionTag row : nbt.children("players")) {
            UUID id = row.uuid("player");
            if (id == null) continue;
            long[] keys = row.getLongArray("cells"), ticks = row.getLongArray("ticks");
            int[] seconds = row.getIntArray("seconds");
            Long2ObjectOpenHashMap<PiggyBank> cells = new Long2ObjectOpenHashMap<>();
            for (int i = 0; i < Math.min(keys.length, Math.min(ticks.length, seconds.length)); i++) {
                PiggyBank cell = new PiggyBank();
                cell.seconds = Float.intBitsToFloat(seconds[i]);
                cell.tick = ticks[i];
                cells.put(keys[i], cell);
            }
            if (!cells.isEmpty()) player2.put(id, cells);
        }
    }

    private static final class PiggyBank {
        double seconds;
        long tick;
    }
}
