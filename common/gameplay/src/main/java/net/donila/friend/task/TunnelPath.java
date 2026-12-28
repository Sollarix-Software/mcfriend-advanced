package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

/** Select a passage crossing the companion and a free side cell to let the owner pass. */
abstract class TunnelPath<W, P, D> {
    abstract long packed(P pos);
    abstract P unpack(long key);
    abstract int x(P pos);
    abstract int z(P pos);
    abstract P above(P pos, int n);
    abstract P side(P pos, D direction);
    abstract Iterable<D> horizontal();
    abstract boolean stands(W world, P pos, double height);
    abstract boolean clear(W world, P pos);
    abstract boolean stalactite(W world, P pos);
    static final int FAR = 12;
    static final int CELL2 = 400;
    private final W world3;
    private final double growth;
    private final P you;
    private final Long2IntOpenHashMap step2 = new Long2IntOpenHashMap();
    private final Long2LongOpenHashMap fromWhere = new Long2LongOpenHashMap();
    private final LongOpenHashSet acrossPrepHim = new LongOpenHashSet();

    TunnelPath(W world3, P you, double growth) {
        this.world3 = world3;
        this.you = you;
        this.growth = growth;
        this.step2.defaultReturnValue(-1);
    }

    final void search(P he) {
        ArrayDeque<P> queue = new ArrayDeque<>();
        step2.put(packed(you), 0);
        queue.add(you);
        if (you.equals(he)) {
            acrossPrepHim.add(packed(you));
        }

        while (!queue.isEmpty() && step2.size() < CELL2) {
            P toward = queue.poll();
            long cl = packed(toward);
            int howMany = step2.get(cl);
            if (howMany < FAR) {
                for (P with : neighbor(world3, toward, growth)) {
                    long sl = packed(with);
                    if (!step2.containsKey(sl)) {
                        step2.put(sl, howMany + 1);
                        fromWhere.put(sl, cl);
                        if (acrossPrepHim.contains(cl) || with.equals(he)) {
                            acrossPrepHim.add(sl);
                        }

                        queue.add(with);
                    }
                }
            }
        }

    }

    private List<P> neighbor(W world3, P toward, double growth) {
        List<P> here = new ArrayList<>(4);
        boolean aboveHead = clear(world3, above(toward, 2));

        for (D sides : horizontal()) {
            P r2 = side(toward, sides);
            if (stands(world3, r2, growth)) {
                here.add(r2);
            } else if (aboveHead && stands(world3, above(r2, 1), growth)) {
                here.add(above(r2, 1));
            } else if (clear(world3, r2) && clear(world3, above(r2, 1)) && stands(world3, above(r2, -1), growth)) {
                here.add(above(r2, -1));
            }
        }

        return here;
    }

    int step2(P toward) {
        return this.step2.get(packed(toward));
    }

    final List<P> ahead(double vx, double vz) {
        long best = 0L;
        int far2 = -1;
        double alongMove = -Double.MAX_VALUE;
        LongIterator path = this.acrossPrepHim.iterator();

        while (path.hasNext()) {
            long cl = path.nextLong();
            int howMany = this.step2.get(cl);
            P toward = unpack(cl);
            double x = (x(toward) - x(you)) * vx + (z(toward) - z(you)) * vz;
            if (howMany > far2 || howMany == far2 && x > alongMove) {
                far2 = howMany;
                alongMove = x;
                best = cl;
            }
        }

        if (far2 < 0) {
            return List.of();
        }

        LinkedList<P> pathValue = new LinkedList<>();
        long toward = best;

        for (int step2 = 0; toward != packed(this.you) && step2 <= 13; step2++) {
            pathValue.addFirst(unpack(toward));
            toward = this.fromWhere.get(toward);
        }

        pathValue.addFirst(this.you);
        return new ArrayList<>(pathValue);
    }

    P fromTheSide(List<P> path, int he, int AHEAD) {
        Set<P> onPrepPath = new HashSet<>(path);

        for (int j = he; j <= Math.min(he + AHEAD, path.size() - 1); j++) {
            for (P with : neighbor(this.world3, path.get(j), this.growth)) {
                if (!onPrepPath.contains(with) && !stalactite(this.world3, with)) {
                    return with;
                }
            }
        }

        return null;
    }
}
