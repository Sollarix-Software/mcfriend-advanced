package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.Set;

/** Flood fill through covered cells, followed by a bounded wall-thickness probe. */
public abstract class ThreatReach<W, P> {
    abstract long pack(int x, int y, int z);
    abstract int unpackX(long pos);
    abstract int unpackY(long pos);
    abstract int unpackZ(long pos);
    abstract boolean open(W world, int x, int y, int z, boolean requireRoof);
    abstract P pos(int x, int y, int z);
    private static final int[][] SIDES = {{0,-1,0}, {0,1,0}, {0,0,-1}, {0,0,1}, {-1,0,0}, {1,0,0}};
    static final int FAR = 24;
    static final int CELL2 = 8000;
    public static final int STONE = 2;
    private final Long2IntOpenHashMap step = new Long2IntOpenHashMap();
    private boolean common;
    private LongOpenHashSet pillar;

    ThreatReach() { step.defaultReturnValue(-1); }

    final void explore(W world, int ox, int oy, int oz, long feet, long head) {
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        for (int dy = 0; dy <= 1; dy++) {
            if (!open(world, ox, oy + dy, oz, true)) continue;
            long from = pack(ox, oy + dy, oz);
            step.put(from, 0);
            queue.enqueue(from);
        }
        while (!queue.isEmpty() && step.size() < CELL2) {
            long here = queue.dequeueLong();
            if (here == feet || here == head) common = true;
            int next = step.get(here) + 1;
            int x = unpackX(here), y = unpackY(here), z = unpackZ(here);
            for (int[] side : SIDES) {
                int nx = x + side[0], ny = y + side[1], nz = z + side[2];
                if (Math.abs(nx - ox) > FAR || Math.abs(ny - oy) > FAR || Math.abs(nz - oz) > FAR) continue;
                long key = pack(nx, ny, nz);
                if (step.containsKey(key) || !open(world, nx, ny, nz, true)) continue;
                step.put(key, next);
                queue.enqueue(key);
            }
        }
    }

    final boolean contains(long key) { return step.containsKey(key); }
    final int steps(long key) { return step.get(key); }

    public boolean empty() {
        return this.step.isEmpty();
    }

    public int cell2() {
        return this.step.size();
    }

    public boolean common() {
        return this.common;
    }

    public double toMove(int x, int z) {
        if (this.pillar == null) {
            this.pillar = new LongOpenHashSet();
            LongIterator nearest = this.step.keySet().iterator();

            while (nearest.hasNext()) {
                long toward = nearest.nextLong();
                this.pillar.add((long)unpackX(toward) << 32 | unpackZ(toward) & 4294967295L);
            }
        }

        double nearest = Double.MAX_VALUE;
        LongIterator var5 = this.pillar.iterator();

        while (var5.hasNext()) {
            long with = var5.nextLong();
            double dx = (int)(with >> 32) - x;
            double dz = (int)with - z;
            nearest = Math.min(nearest, dx * dx + dz * dz);
        }

        return Math.sqrt(nearest);
    }

    public double toCell(int x, int y, int z) {
        double nearest = Double.MAX_VALUE;
        LongIterator all = this.step.keySet().iterator();

        while (all.hasNext()) {
            long toward = all.nextLong();
            double dx = unpackX(toward) - x;
            double dy = unpackY(toward) - y;
            double dz = unpackZ(toward) - z;
            nearest = Math.min(nearest, dx * dx + dy * dy + dz * dz);
        }

        return Math.sqrt(nearest);
    }

    public final void wall2(W world, int stone, Set<P> result) {
        Long2IntOpenHashMap depth = new Long2IntOpenHashMap();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        LongIterator it = step.keySet().iterator();
        while (it.hasNext()) {
            long cell = it.nextLong();
            queue.enqueue(cell);
            depth.put(cell, 0);
        }
        while (!queue.isEmpty()) {
            long here = queue.dequeueLong();
            int layer = depth.get(here);
            if (layer >= stone) continue;
            int x = unpackX(here), y = unpackY(here), z = unpackZ(here);
            for (int[] side : SIDES) {
                int nx = x + side[0], ny = y + side[1], nz = z + side[2];
                long key = pack(nx, ny, nz);
                if (depth.containsKey(key) || open(world, nx, ny, nz, false)) continue;
                depth.put(key, layer + 1);
                queue.enqueue(key);
                result.add(pos(nx, ny, nz));
            }
        }
    }
}
