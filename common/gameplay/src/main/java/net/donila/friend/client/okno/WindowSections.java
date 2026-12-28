package net.donila.friend.client.okno;

import net.donila.friend.platform.ClientOnly;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.donila.friend.okno.BoryaWindowWorld;
import java.util.function.Consumer;
import java.util.function.LongFunction;

/** Client-side section cache. Only the section codec and the block-state test need game-specific code. */
@ClientOnly
abstract class WindowSections {
    final Long2ObjectOpenHashMap<WorldCopy.Piece> piece2 = new Long2ObjectOpenHashMap<>();
    final LongOpenHashSet dirty = new LongOpenHashSet();
    final LongArrayList cleared = new LongArrayList();
    private final Long2IntOpenHashMap top2 = new Long2IntOpenHashMap();
    private int borya = -1;
    private long lastWhere = Long.MIN_VALUE;
    private WorldCopy.Piece last;

    abstract long sectionKey(int x, int y, int z);
    abstract int sectionX(long key);
    abstract int sectionY(long key);
    abstract int sectionZ(long key);
    abstract boolean solid(WorldCopy.Piece piece, int x, int y, int z);

    final void apply(BoryaWindowWorld m, java.util.function.Function<BoryaWindowWorld.Piece, WorldCopy.Piece> decode) {
        if (m.borya() != this.borya) {
            this.clearAway();
            this.borya = m.borya();
        }

        for (long where : m.byTake()) {
            if (this.piece2.remove(where) != null) {
                this.cleared.add(where);
                this.dirty.remove(where);
                this.neighbor(where);
            }
        }

        for (BoryaWindowWorld.Piece toward : m.piece2()) {
            WorldCopy.Piece piece;
            try {
                piece = decode.apply(toward);
            } catch (RuntimeException malformed) {
                continue;
            }
            this.piece2.put(toward.where(), piece);
            this.dirty.add(toward.where());
            this.neighbor(toward.where());
        }

        this.lastWhere = Long.MIN_VALUE;
        this.last = null;
        this.top2.clear();
    }

    private void neighbor(long where) {
        int x = sectionX(where), y = sectionY(where), z = sectionZ(where);
        mark(x + 1, y, z);
        mark(x - 1, y, z);
        mark(x, y + 1, z);
        mark(x, y - 1, z);
        mark(x, y, z + 1);
        mark(x, y, z - 1);
    }

    private void mark(int x, int y, int z) {
        long key = sectionKey(x, y, z);
        if (piece2.containsKey(key)) dirty.add(key);
    }

    void clearAway() {
        this.cleared.addAll(this.piece2.keySet());
        this.piece2.clear();
        this.dirty.clear();
        this.borya = -1;
        this.top2.clear();
        this.lastWhere = Long.MIN_VALUE;
        this.last = null;
    }

    boolean exists(long where) {
        return this.piece2.containsKey(where);
    }

    final WorldCopy.Piece piece3(int x, int y, int z) {
        long where = sectionKey(x >> 4, y >> 4, z >> 4);
        if (where != this.lastWhere) {
            this.last = this.piece2.get(where);
            this.lastWhere = where;
        }

        return this.last;
    }

    int top(int x, int z) {
        long key = (long)x << 32 ^ z & 4294967295L;
        if (this.top2.containsKey(key)) {
            return this.top2.get(key);
        }

        int sx = x >> 4;
        int sz = z >> 4;
        int lower = Integer.MAX_VALUE;
        int top = Integer.MIN_VALUE;
        LongIterator answer = this.piece2.keySet().iterator();

        while (answer.hasNext()) {
            long where = answer.nextLong();
            if (sectionX(where) == sx && sectionZ(where) == sz) {
                lower = Math.min(lower, sectionY(where));
                top = Math.max(top, sectionY(where));
            }
        }

        int answerValue = lower == Integer.MAX_VALUE ? Integer.MIN_VALUE : lower << 4;

        scan:
        for (int sy = top; sy >= lower && lower != Integer.MAX_VALUE; sy--) {
            WorldCopy.Piece toward = this.piece2.get(sectionKey(sx, sy, sz));
            if (toward != null) {
                for (int ly = 15; ly >= 0; ly--) {
                    if (solid(toward, x & 15, ly, z & 15)) {
                        answerValue = (sy << 4) + ly + 1;
                        break scan;
                    }
                }
            }
        }

        this.top2.put(key, answerValue);
        return answerValue;
    }

    final <T> void rebuild(Long2ObjectOpenHashMap<T> grid, double x, double y, double z,
                           Consumer<T> release, LongFunction<T> build) {
        for (long key : cleared.toLongArray()) {
            T old = grid.remove(key);
            if (old != null) release.accept(old);
        }
        cleared.clear();
        long start = System.nanoTime();
        while (!dirty.isEmpty() && System.nanoTime() - start < 5_000_000L) {
            long key = nearest(x, y, z);
            dirty.remove(key);
            T old = grid.remove(key);
            if (old != null) release.accept(old);
            T next = build.apply(key);
            if (next != null) grid.put(key, next);
        }
    }

    private long nearest(double x, double y, double z) {
        long best = 0L;
        double nearest = Double.MAX_VALUE;
        LongIterator it = dirty.iterator();
        while (it.hasNext()) {
            long key = it.nextLong();
            double dx = (sectionX(key) << 4) + 8 - x;
            double dy = (sectionY(key) << 4) + 8 - y;
            double dz = (sectionZ(key) << 4) + 8 - z;
            double d = dx * dx + dy * dy + dz * dz;
            if (d < nearest) {
                nearest = d;
                best = key;
            }
        }
        return best;
    }
}
