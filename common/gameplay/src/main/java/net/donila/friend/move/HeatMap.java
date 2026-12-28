package net.donila.friend.move;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Predict lava propagation, then flood distances through collision-free cells. */
public abstract class HeatMap<P, D> {
    public static final int REACH = 3;
    public static final int MARGIN = 5;
    public static final int COLD = 6;
    private static final int AHEAD_TICKS = 60;
    private static final double[] TOLL = {100.0, 20.0, 8.0, 3.0};
    private static final byte[] COLD_FIELD = new byte[0];
    static final long[] NOTHING = new long[0];
    final Map<Long, long[]> sources = new HashMap<>();
    private final Set<Long> future = new HashSet<>();
    private final Map<Long, byte[]> fields = new HashMap<>();
    private final int dropOff;
    private final int steps;

    protected HeatMap(boolean ultraWarm) {
        this.dropOff = ultraWarm ? 1 : 2;
        this.steps = Math.max(1, AHEAD_TICKS / (ultraWarm ? 10 : 30));
    }

    abstract long sectionKey(int x, int y, int z);
    abstract int x(long packed);
    abstract int y(long packed);
    abstract int z(long packed);
    abstract long packed(P pos);
    abstract long[] sources(int sectionX, int sectionY, int sectionZ);
    abstract boolean open(int x, int y, int z);
    abstract P below(P pos);
    abstract boolean holds(P pos);
    abstract Iterable<D> horizontal();
    abstract P relative(P pos, D side);

    final int heat(int x, int y, int z) {
        byte[] field = field(x >> 4, y >> 4, z >> 4);
        return field == COLD_FIELD ? COLD : field[index(x & 15, y & 15, z & 15)];
    }

    static double cost(int heat, double walkCost) {
        return heat > REACH ? 0.0 : TOLL[heat] * walkCost;
    }

    private static int index(int x, int y, int z) {
        return y << 8 | z << 4 | x;
    }

    private byte[] field(int sectionX, int sectionY, int sectionZ) {
        long key = sectionKey(sectionX, sectionY, sectionZ);
        byte[] known = this.fields.get(key);
        if (known != null) {
            return known;
        }

        int pad = COLD;
        int size = 16 + 2 * pad;
        int baseX = (sectionX << 4) - pad;
        int baseY = (sectionY << 4) - pad;
        int baseZ = (sectionZ << 4) - pad;
        byte[] far = null;
        byte[] open = null;
        IntArrayList[] wave = null;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (long packed : this.sources(sectionX + dx, sectionY + dy, sectionZ + dz)) {
                        int x = x(packed) - baseX;
                        int y = y(packed) - baseY;
                        int z = z(packed) - baseZ;
                        if (x >= 0 && y >= 0 && z >= 0 && x < size && y < size && z < size) {
                            if (far == null) {
                                far = new byte[size * size * size];
                                open = new byte[far.length];
                                Arrays.fill(far, (byte)COLD);
                                wave = new IntArrayList[COLD];

                                for (int i = 0; i <= MARGIN; i++) {
                                    wave[i] = new IntArrayList();
                                }
                            }

                            int start = this.future.contains(packed) ? 1 : 0;
                            int i = (y * size + z) * size + x;
                            if (start < far[i]) {
                                far[i] = (byte)start;
                                wave[start].add(i);
                            }
                        }
                    }
                }
            }
        }

        if (far == null) {
            this.fields.put(key, COLD_FIELD);
            return COLD_FIELD;
        }

        for (int level = 0; level < MARGIN; level++) {
            IntArrayList now = wave[level];

            for (int k = 0; k < now.size(); k++) {
                int i = now.getInt(k);
                if (far[i] == level) {
                    int x = i % size;
                    int z = i / size % size;
                    int y = i / (size * size);

                    for (int ox = -1; ox <= 1; ox++) {
                        for (int oy = -1; oy <= 1; oy++) {
                            for (int oz = -1; oz <= 1; oz++) {
                                int nx = x + ox;
                                int ny = y + oy;
                                int nz = z + oz;
                                if (nx >= 0 && ny >= 0 && nz >= 0 && nx < size && ny < size && nz < size) {
                                    int n = (ny * size + nz) * size + nx;
                                    if (far[n] > level + 1) {
                                        if (open[n] == 0) {
                                            open[n] = (byte)(open(baseX + nx, baseY + ny, baseZ + nz) ? 1 : 2);
                                        }

                                        if (open[n] == 1) {
                                            far[n] = (byte)(level + 1);
                                            wave[level + 1].add(n);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        byte[] field = null;

        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    byte heat = far[((y + pad) * size + z + pad) * size + x + pad];
                    if (heat < COLD) {
                        if (field == null) {
                            field = new byte[4096];
                            Arrays.fill(field, (byte)COLD);
                        }

                        field[index(x, y, z)] = heat;
                    }
                }
            }
        }

        byte[] made = field == null ? COLD_FIELD : field;
        this.fields.put(key, made);
        return made;
    }

    static final class Flow<P> {
        final P pos;
        final int amount;
        final boolean source;

        Flow(P pos, int amount, boolean source) {
            this.pos = pos;
            this.amount = amount;
            this.source = source;
        }
    }

    final void spread(List<Flow<P>> flows, LongArrayList found) {
        Set<Long> seen = new HashSet<>();
        List<Flow<P>> frontier = flows;
        for (int step = 0; step < steps && !frontier.isEmpty(); step++) {
            List<Flow<P>> next = new ArrayList<>();
            for (Flow<P> flow : frontier) {
                P lower = below(flow.pos);
                if (holds(lower)) {
                    reach(lower, 8, seen, found, next);
                    if (!flow.source) continue;
                }
                int left = flow.amount - dropOff;
                if (left <= 0) continue;
                for (D side : horizontal()) {
                    P aside = relative(flow.pos, side);
                    if (holds(aside)) reach(aside, left, seen, found, next);
                }
            }
            frontier = next;
        }
    }

    private void reach(P pos, int amount, Set<Long> seen, LongArrayList found, List<Flow<P>> next) {
        long packed = packed(pos);
        if (seen.add(packed)) {
            found.add(packed);
            future.add(packed);
            next.add(new Flow<>(pos, amount, false));
        }
    }

    /** Palettes and chunk sections expose different indices, but use the same search order. */
    abstract static class Section<P> {
        abstract boolean hot(int x, int y, int z);
        abstract P position(int x, int y, int z);
        abstract boolean lava();
        abstract boolean buried(P cell);
        abstract Flow<P> flow(P cell);
    }

    final long[] collect(long key, int sectionX, int sectionY, int sectionZ, Section<P> section) {
        if (section == null) {
            sources.put(key, NOTHING);
            return NOTHING;
        }
        LongArrayList found = new LongArrayList();
        List<Flow<P>> flows = new ArrayList<>();
        for (int y = 0; y < 16; y++) {
            for (int z = 0; z < 16; z++) {
                for (int x = 0; x < 16; x++) {
                    if (!section.hot(x, y, z)) continue;
                    P cell = section.position((sectionX << 4) + x, (sectionY << 4) + y, (sectionZ << 4) + z);
                    if (section.lava()) {
                        if (section.buried(cell)) continue;
                        flows.add(section.flow(cell));
                    }
                    found.add(packed(cell));
                }
            }
        }
        spread(flows, found);
        long[] result = found.toLongArray();
        sources.put(key, result);
        return result;
    }
}
