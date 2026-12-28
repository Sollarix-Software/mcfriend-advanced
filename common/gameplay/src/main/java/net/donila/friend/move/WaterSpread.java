package net.donila.friend.move;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Forecast moving water, then mark the two surrounding bands of walkable cells. */
abstract class WaterSpread<P, D> {
    private static final int RADIUS = 8;
    private static final double[] TOLL = {10.0, 5.0, 2.0};

    static double cost(int level, double walkCost) {
        return level >= TOLL.length ? 0.0 : TOLL[level] * walkCost;
    }

    /** Scan only loaded sections. Preserve X/Z/Y section order and Y/Z/X block order. */
    abstract static class Scan<P, D> extends WaterSpread<P, D> {
        abstract boolean chunk(int x, int z);
        abstract boolean section(int y);
        abstract Flow<P> scheduled(int x, int y, int z);

        final Map<Long, Byte> scan(int cx, int cy, int cz) {
            List<Flow<P>> flowing = new ArrayList<>();
            for (int sx = (cx - RADIUS) >> 4; sx <= (cx + RADIUS) >> 4; sx++) {
                for (int sz = (cz - RADIUS) >> 4; sz <= (cz + RADIUS) >> 4; sz++) {
                    if (!chunk(sx, sz)) continue;
                    int x0 = Math.max(sx << 4, cx - RADIUS);
                    int x1 = Math.min((sx << 4) + 15, cx + RADIUS);
                    int z0 = Math.max(sz << 4, cz - RADIUS);
                    int z1 = Math.min((sz << 4) + 15, cz + RADIUS);
                    for (int sy = (cy - RADIUS) >> 4; sy <= (cy + RADIUS) >> 4; sy++) {
                        if (!section(sy)) continue;
                        int y0 = Math.max(sy << 4, cy - RADIUS);
                        int y1 = Math.min((sy << 4) + 15, cy + RADIUS);
                        for (int y = y0; y <= y1; y++) {
                            for (int z = z0; z <= z1; z++) {
                                for (int x = x0; x <= x1; x++) {
                                    Flow<P> water = scheduled(x, y, z);
                                    if (water != null && moves(water.pos, water.source, water.amount)) {
                                        flowing.add(water);
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return flowing.isEmpty() ? java.util.Collections.emptyMap() : forecast(flowing);
        }
    }

    abstract P offset(P pos, int x, int y, int z);
    abstract Iterable<D> horizontal();
    abstract P relative(P pos, D side);
    abstract long key(P pos);
    abstract boolean holds(P pos);
    abstract boolean open(P pos);

    static final class Flow<P> {
        final P pos;
        final int amount;
        final boolean source;

        Flow(P pos, int amount, boolean source) {
            this.pos = pos;
            this.amount = source ? 8 : amount;
            this.source = source;
        }
    }

    boolean moves(P pos, boolean source, int amount) {
        if (holds(offset(pos, 0, -1, 0))) return true;
        if (!source && amount <= 1) return false;
        for (D side : horizontal()) if (holds(relative(pos, side))) return true;
        return false;
    }

    Map<Long, Byte> forecast(List<Flow<P>> flowing) {
        Map<Long, Byte> levels = new HashMap<>();
        List<P> wave = new ArrayList<>();
        for (Flow<P> flow : flowing) {
            if (levels.put(key(flow.pos), (byte)0) == null) wave.add(flow.pos);
        }
        List<Flow<P>> frontier = flowing;
        for (int step = 0; step < 8 && !frontier.isEmpty(); step++) {
            List<Flow<P>> next = new ArrayList<>();
            for (Flow<P> flow : frontier) {
                P below = offset(flow.pos, 0, -1, 0);
                boolean falls = holds(below);
                if (falls) reach(below, 8, levels, wave, next);
                if ((falls && !flow.source) || flow.amount <= 1) continue;
                for (D side : horizontal()) {
                    P aside = relative(flow.pos, side);
                    if (holds(aside)) reach(aside, flow.amount - 1, levels, wave, next);
                }
            }
            frontier = next;
        }
        for (int step = 1; step <= 2 && !wave.isEmpty(); step++) {
            List<P> next = new ArrayList<>();
            for (P from : wave) {
                for (int x = -1; x <= 1; x++) {
                    for (int y = -1; y <= 1; y++) {
                        for (int z = -1; z <= 1; z++) {
                            P to = offset(from, x, y, z);
                            long key = key(to);
                            if (levels.containsKey(key) || !open(to)) continue;
                            levels.put(key, (byte)step);
                            next.add(to);
                        }
                    }
                }
            }
            wave = next;
        }
        return levels;
    }

    private void reach(P pos, int amount, Map<Long, Byte> levels, List<P> wave, List<Flow<P>> next) {
        if (levels.putIfAbsent(key(pos), (byte)0) != null) return;
        wave.add(pos);
        next.add(new Flow<>(pos, amount, false));
    }
}
