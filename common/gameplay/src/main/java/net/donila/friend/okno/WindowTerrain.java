package net.donila.friend.okno;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntBinaryOperator;
import net.donila.friend.okno.BoryaWindowWorld.Piece;
import net.donila.friend.okno.WorldAroundBorya.Seen;
import net.donila.friend.okno.WorldAroundBorya.Sent;

/** Server-side visibility and packet budgeting for one viewer, independent of section storage. */
abstract class WindowTerrain {
    public static final int AROUND = 2;
    public static final int UP_DOWN = 1;
    static final int BOUND = 700000;
    static final long FLOOD_TIME_N_IN = 20L;
    static final int POUR_MORE_TO = 32768;

    private static final int W = AROUND * 2 + 1;
    private static final int H = UP_DOWN * 2 + 1;
    static final int COUNT = W * W * H;
    private static final int[][] SIDES = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

    abstract void column(int x, int z);
    abstract boolean section(int index, int y);
    abstract long key(int x, int y, int z);
    abstract boolean opensAt(int section, int x, int y, int z);
    abstract Piece raw(int section, long key);
    abstract void mask(int section, int x, int y, int z, Seen seen);
    abstract Piece masked(long key, Piece original);

    static int sectionIndex(int x, int y, int z) {
        return (x * H + y) * W + z;
    }

    private boolean opensAt(Seen seen, int x, int y, int z) {
        int section = sectionIndex((x - seen.x0) >> 4, (y - seen.y0) >> 4, (z - seen.z0) >> 4);
        return opensAt(section, x, y, z);
    }

    private Seen flood(int x0, int y0, int z0, int feetX, int feetY, int feetZ, int eyeX, int eyeY, int eyeZ) {
        Seen seen = new Seen(x0, y0, z0, W << 4, H << 4);
        int[] queue = new int[seen.width * seen.height * seen.width];
        int tail = enqueue(seen, queue, 0, feetX, feetY, feetZ, true);
        tail = enqueue(seen, queue, tail, eyeX, eyeY, eyeZ, true);
        spread(seen, queue, tail, queue.length);
        return seen;
    }

    private int enqueue(Seen seen, int[] queue, int tail, int x, int y, int z, boolean seed) {
        int i = seen.where(x, y, z);
        if (i >= 0 && !seen.flood2.get(i) && (seed || opensAt(seen, x, y, z))) {
            seen.flood2.set(i);
            queue[tail++] = i;
        }
        return tail;
    }

    private void spread(Seen seen, int[] queue, int tail, int limit) {
        int head = 0;
        while (head < tail && tail < limit) {
            int i = queue[head++];
            int x = seen.x0 + i / (seen.width * seen.height);
            int y = seen.y0 + i / seen.width % seen.height;
            int z = seen.z0 + i % seen.width;
            for (int[] side : SIDES) {
                tail = enqueue(seen, queue, tail, x + side[0], y + side[1], z + side[2], false);
            }
        }
    }

    private boolean expand(Seen seen, int x0, int y0, int z0) {
        // The last expansion may enqueue all six neighbours before the limit is reached.
        int[] queue = new int[POUR_MORE_TO + SIDES.length];
        int tail = 0;
        for (int y = y0; y < y0 + 16; y++) {
            for (int z = z0; z < z0 + 16; z++) {
                for (int x = x0; x < x0 + 16; x++) {
                    if (!seen.flood(x, y, z) && seen.saw(x, y, z, false)) {
                        tail = enqueue(seen, queue, tail, x, y, z, false);
                    }
                }
            }
        }
        spread(seen, queue, tail, POUR_MORE_TO);
        return tail > 0;
    }

    final BoryaWindowWorld capture(Sent was, int entity, Object dimension, long now, long stands,
            int x, int y, int z, int eyeX, int eyeY, int eyeZ) {
        if (was.borya != entity || was.world3 != dimension) {
            was.clear();
            was.borya = entity;
            was.world3 = dimension;
        }
        int sx = (x >> 4) - AROUND, sy = (y >> 4) - UP_DOWN, sz = (z >> 4) - AROUND;
        long[] keys = new long[COUNT];
        Piece[] source = new Piece[COUNT];
        for (int dx = 0; dx < W; dx++) {
            for (int dz = 0; dz < W; dz++) {
                column(sx + dx, sz + dz);
                for (int dy = 0; dy < H; dy++) {
                    int i = sectionIndex(dx, dy, dz);
                    if (section(i, sy + dy)) keys[i] = key(sx + dx, sy + dy, sz + dz);
                }
            }
        }
        boolean refresh = was.saw22 == null || was.sawWhere != stands || now - was.sawIn >= FLOOD_TIME_N_IN || now < was.sawIn;
        if (refresh) {
            was.saw22 = flood(sx << 4, sy << 4, sz << 4, x, y, z, eyeX, eyeY, eyeZ);
            was.sawWhere = stands;
            was.sawIn = now;
            was.sawNumber++;
        }
        boolean changed = false;
        for (int i = 0; i < COUNT; i++) {
            Piece piece = raw(i, keys[i]);
            if (piece == null) continue;
            source[i] = piece;
            Snapshot previous = was.snapshot.get(keys[i]);
            if (!refresh && previous != null && previous.raw() != print(piece)) {
                changed |= expand(was.saw22, (sx + i / (H * W)) << 4, (sy + i / W % H) << 4, (sz + i % W) << 4);
            }
        }
        if (changed) was.sawNumber++;

        Set<Long> needed = new HashSet<>();
        List<Piece> updates = new ArrayList<>();
        int size = 0;
        // Preserve the established X, Z, Y order when the packet budget runs out.
        for (int dx = 0; dx < W; dx++) {
            for (int dz = 0; dz < W; dz++) {
                for (int dy = 0; dy < H; dy++) {
                    int i = sectionIndex(dx, dy, dz);
                    if (source[i] == null) continue;
                    long where = keys[i];
                    needed.add(where);
                    Piece visible = visible(was, i, where, source[i], (sx + dx) << 4, (sy + dy) << 4, (sz + dz) << 4);
                    int signature = print(visible);
                    Integer previous = was.piece2.get(where);
                    if (previous != null && previous == signature) continue;
                    int weight = visible.block2().length + visible.sky().length + visible.lightN().length + 16;
                    if (!updates.isEmpty() && size + weight > BOUND) continue;
                    updates.add(visible);
                    size += weight;
                    was.piece2.put(where, signature);
                }
            }
        }
        was.snapshot.keySet().retainAll(needed);
        long[] removed = was.piece2.keySet().stream().filter(k -> !needed.contains(k)).mapToLong(Long::longValue).toArray();
        for (long where : removed) was.piece2.remove(where);
        return updates.isEmpty() && removed.length == 0 ? null : new BoryaWindowWorld(entity, updates, removed);
    }

    private Piece visible(Sent was, int i, long where, Piece source, int x0, int y0, int z0) {
        int signature = print(source);
        Snapshot previous = was.snapshot.get(where);
        if (previous != null && previous.raw() == signature && previous.flood() == was.sawNumber) return previous.piece3();
        for (int y = y0; y < y0 + 16; y++) {
            for (int z = z0; z < z0 + 16; z++) {
                for (int x = x0; x < x0 + 16; x++) {
                    mask(i, x, y, z, was.saw22);
                }
            }
        }
        Piece result = masked(where, source);
        was.snapshot.put(where, new Snapshot(signature, was.sawNumber, result));
        return result;
    }

    static byte[] sky(IntBinaryOperator read) {
        byte[] bytes = new byte[2048];
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int value = read.applyAsInt(x, z);
                for (int y = 0; y < 16; y++) placed2(bytes, x, y, z, value);
            }
        }
        return compact(bytes);
    }

    static byte[] compact(byte[] bytes) {
        int value = bytes[0] & 15;
        byte repeated = (byte)(value | value << 4);
        for (byte b : bytes) if (b != repeated) return bytes;
        return new byte[]{(byte)value};
    }

    static void placed2(byte[] bytes, int x, int y, int z, int v) {
        int i = y << 8 | z << 4 | x;
        int shift = (i & 1) << 2;
        bytes[i >> 1] = (byte)(bytes[i >> 1] & ~(15 << shift) | (v & 15) << shift);
    }

    static int print(BoryaWindowWorld.Piece toward) {
        return (Arrays.hashCode(toward.block2()) * 31 + Arrays.hashCode(toward.sky())) * 31 + Arrays.hashCode(toward.lightN());
    }

    static class Visibility {
        final int x0;
        final int y0;
        final int z0;
        final int width;
        final int height;
        final BitSet flood2;

        Visibility(int x0, int y0, int z0, int width, int height) {
            this.x0 = x0;
            this.y0 = y0;
            this.z0 = z0;
            this.width = width;
            this.height = height;
            this.flood2 = new BitSet(width * height * width);
        }

        int where(int x, int y, int z) {
            int dx = x - this.x0;
            int dy = y - this.y0;
            int dz = z - this.z0;
            return dx >= 0 && dy >= 0 && dz >= 0 && dx < this.width && dy < this.height && dz < this.width ? (dx * this.height + dy) * this.width + dz : -1;
        }

        boolean flood(int x, int y, int z) {
            int i = this.where(x, y, z);
            return i >= 0 && this.flood2.get(i);
        }

        boolean saw(int x, int y, int z, boolean opens) {
            return this.flood(x, y, z)
                ? true
                : !opens
                    && (
                        this.flood(x + 1, y, z)
                            || this.flood(x - 1, y, z)
                            || this.flood(x, y + 1, z)
                            || this.flood(x, y - 1, z)
                            || this.flood(x, y, z + 1)
                            || this.flood(x, y, z - 1)
                    );
        }
    }

    static class Cache {
        void clear() {
            piece2.clear();
            snapshot.clear();
            saw22 = null;
            world3 = null;
            borya = -1;
        }

        int borya = -1;
        Object world3;
        final Map<Long, Integer> piece2 = new HashMap<>();
        WorldAroundBorya.Seen saw22;
        long sawWhere = Long.MIN_VALUE;
        long sawIn = Long.MIN_VALUE;
        int sawNumber;
        final Map<Long, Snapshot> snapshot = new HashMap<>();
    }

    record Snapshot(int raw, int flood, BoryaWindowWorld.Piece piece3) {
    }
}
