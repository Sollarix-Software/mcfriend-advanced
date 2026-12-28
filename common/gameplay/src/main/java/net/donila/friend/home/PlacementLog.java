package net.donila.friend.home;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;

/** Chunk-indexed placement marks and sapling transitions. The native owner persists both sets. */
final class PlacementLog {
    private final Runnable dirty;
    PlacementLog(Runnable dirty) { this.dirty = dirty; }

    private static final int BOUND = 16384;
    final Long2ObjectOpenHashMap<LongOpenHashSet> piece2 = new Long2ObjectOpenHashMap<>();
    private static int places;
    final LongOpenHashSet grow = new LongOpenHashSet();
    private long saplingCleared = Long.MIN_VALUE;
    private long saplingWhen = -1L;
    private final LongArrayList freshWhere = new LongArrayList();
    private final LongArrayList freshWhen = new LongArrayList();
    public static final long REMEMBERS_FRESH = 6000L;

    public static void placesBegan() {
        places++;
    }

    public static void placesEnded() {
        if (places > 0) {
            places--;
        }
    }

    public static void reset() {
        places = 0;
    }

    void changed(long pos, long now, boolean air, boolean liquid, boolean log, boolean sapling,
            java.util.function.BooleanSupplier noCollision) {
        if (places > 0 && !air && !liquid) {
            noteDown(pos);
            remember(pos, now);
            return;
        }
        if (log && saplingCleared == pos && saplingWhen == now && grow.add(pos)) dirty.run();
        if (!log && grow.remove(pos)) dirty.run();
        if (!exists(pos)) return;
        if (sapling && air) {
            saplingCleared = pos;
            saplingWhen = now;
        }
        if (sapling && log && grow.add(pos)) dirty.run();
        if (air || liquid || noCollision.getAsBoolean()) tookOff(pos);
    }

    public boolean exists(long pos) {
        LongOpenHashSet cell2 = (LongOpenHashSet)this.piece2.get(PackedPosition.chunk(PackedPosition.getX(pos) >> 4, PackedPosition.getZ(pos) >> 4));
        return cell2 != null && cell2.contains(pos);
    }

    public boolean grow(long pos) {
        return this.grow.contains(pos);
    }

    void remember(long pos, long whenName) {
        this.freshWhere.add(pos);
        this.freshWhen.add(whenName);
        int old = 0;

        while (old < this.freshWhen.size() && whenName - this.freshWhen.getLong(old) > REMEMBERS_FRESH) {
            old++;
        }

        if (old > 0) {
            this.freshWhere.removeElements(0, old);
            this.freshWhen.removeElements(0, old);
        }
    }

    public <P> List<P> fresh(long center, int radius, long withOfWhat, java.util.function.LongFunction<P> unpack) {
        List<P> found = new ArrayList<>();

        for (int i = 0; i < this.freshWhere.size(); i++) {
            if (this.freshWhen.getLong(i) >= withOfWhat) {
                long p = this.freshWhere.getLong(i);
                if (Math.abs(PackedPosition.getX(p) - PackedPosition.getX(center)) <= radius && Math.abs(PackedPosition.getY(p) - PackedPosition.getY(center)) <= radius && Math.abs(PackedPosition.getZ(p) - PackedPosition.getZ(center)) <= radius) {
                    found.add(unpack.apply(p));
                }
            }
        }

        return found;
    }

    public boolean existsNearby(long center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                int x = PackedPosition.getX(center) + dx;
                int z = PackedPosition.getZ(center) + dz;
                LongOpenHashSet cell2 = (LongOpenHashSet)this.piece2.get(PackedPosition.chunk(x >> 4, z >> 4));
                if (cell2 != null) {
                    for (int dy = -radius; dy <= radius; dy++) {
                        if (cell2.contains(PackedPosition.asLong(x, PackedPosition.getY(center) + dy, z))) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    public void noteDown(long pos) {
        long piece3 = PackedPosition.chunk(PackedPosition.getX(pos) >> 4, PackedPosition.getZ(pos) >> 4);
        if (((LongOpenHashSet)this.piece2.computeIfAbsent(piece3, (java.util.function.LongFunction<LongOpenHashSet>) toward -> new LongOpenHashSet())).add(pos)) {
            dirty.run();
        }
    }

    public void tookOff(long pos) {
        long piece3 = PackedPosition.chunk(PackedPosition.getX(pos) >> 4, PackedPosition.getZ(pos) >> 4);
        LongOpenHashSet cell2 = (LongOpenHashSet)this.piece2.get(piece3);
        if (cell2 != null && cell2.remove(pos)) {
            if (cell2.isEmpty()) {
                this.piece2.remove(piece3);
            }

            dirty.run();
        }
    }

    public long[] nearby(long center, int radius) {
        LongArrayList found = new LongArrayList();
        int towardX0 = PackedPosition.getX(center) - radius >> 4;
        int towardX1 = PackedPosition.getX(center) + radius >> 4;
        int towardZ0 = PackedPosition.getZ(center) - radius >> 4;
        int towardZ1 = PackedPosition.getZ(center) + radius >> 4;

        for (int kx = towardX0; kx <= towardX1; kx++) {
            for (int towardZ = towardZ0; towardZ <= towardZ1; towardZ++) {
                LongOpenHashSet cell2 = (LongOpenHashSet)this.piece2.get(PackedPosition.chunk(kx, towardZ));
                if (cell2 != null) {
                    LongIterator var11 = cell2.iterator();

                    while (var11.hasNext()) {
                        long toward = var11.nextLong();
                        if (Math.abs(PackedPosition.getX(toward) - PackedPosition.getX(center)) <= radius
                            && Math.abs(PackedPosition.getY(toward) - PackedPosition.getY(center)) <= radius
                            && Math.abs(PackedPosition.getZ(toward) - PackedPosition.getZ(center)) <= radius) {
                            found.add(toward);
                            if (found.size() >= BOUND) {
                                return found.toLongArray();
                            }
                        }
                    }
                }
            }
        }

        return found.toLongArray();
    }

}
