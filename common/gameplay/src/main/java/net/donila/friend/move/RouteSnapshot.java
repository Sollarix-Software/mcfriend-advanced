package net.donila.friend.move;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.Executor;
import java.util.function.IntBinaryOperator;

/** A missing section is air. An uncaptured column is a barrier, never a shortcut. */
public abstract class RouteSnapshot<W, S, B> {
    static final class Cache<W, S> {
        private final Map<W, RouteColumns.TickCache<Column<S>>> worlds = new WeakHashMap<>();

        void clear() {
            for (RouteColumns.TickCache<Column<S>> cache : worlds.values()) cache.clear();
        }

        RouteColumns<W, Column<S>> around(W world, Executor server, int x, int z, int radius,
                                          RouteColumns.Capture<W, Column<S>> capture) {
            return new RouteColumns<>(world, server, x, z, radius,
                    worlds.computeIfAbsent(world, ignored -> new RouteColumns.TickCache<>()), capture);
        }
    }

    static final class Column<S> {
        private final S[] sections;
        private final int[] tops = new int[256];

        Column(S[] sections, IntBinaryOperator heightmap) {
            this.sections = sections;
            for (int i = 0; i < tops.length; i++) tops[i] = heightmap.applyAsInt(i & 15, i >> 4) + 1;
        }

        S at(int index) {
            return index < 0 || index >= sections.length ? null : sections[index];
        }
    }

    private final RouteColumns<W, Column<S>> chunks;
    final int minY;
    final int height;
    private final boolean ultraWarm;
    private final B air;
    private final B unknownBlock;
    private int unknown;

    RouteSnapshot(RouteColumns<W, Column<S>> chunks, int minY, int height, boolean ultraWarm, B air, B unknownBlock) {
        this.chunks = chunks;
        this.minY = minY;
        this.height = height;
        this.ultraWarm = ultraWarm;
        this.air = air;
        this.unknownBlock = unknownBlock;
    }

    public final boolean ultraWarm() { return ultraWarm; }
    public final int unknown() { return unknown; }
    public final int size() { return chunks.size(); }
    final void cancel() { chunks.cancel(); }

    public final S section(int x, int y, int z) {
        Column<S> column = chunks.get(x, z);
        return column == null ? null : column.at(y - (minY >> 4));
    }

    abstract B read(S section, int x, int y, int z);

    final B block(int x, int y, int z) {
        if (y < minY || y >= minY + height) return air;
        Column<S> column = chunks.get(x >> 4, z >> 4);
        if (column == null) {
            unknown++;
            return unknownBlock;
        }
        S section = column.at((y - minY) >> 4);
        return section == null ? air : read(section, x & 15, y & 15, z & 15);
    }

    public final int top(int x, int z) {
        Column<S> column = chunks.get(x >> 4, z >> 4);
        return column == null ? Integer.MIN_VALUE : column.tops[(z & 15) * 16 + (x & 15)];
    }
}
