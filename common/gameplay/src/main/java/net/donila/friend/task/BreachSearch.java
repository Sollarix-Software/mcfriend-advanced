package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import java.util.Set;

/** Reverse 0–1 breadth-first search. Crossing a home door costs one, open ground costs zero.
 * Reconstruct the path towards the companion to find a door that can be shut from inside.
 */
abstract class BreachSearch<W, P, D> {
    static final double GROWTH = 1.95;
    static final double WIDTH = 0.6;
    static final double STEP2 = 0.6;
    static final double JUMP = 1.125;
    static final int STREET = 8;
    static final int CELL2 = 20000;

    abstract Breach.Result answer(Breach.Kind kind, P door, P inside, int cells);
    abstract long pack(P pos);
    abstract P unpack(long key);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract Iterable<D> horizontal();
    abstract D opposite(D direction);
    abstract int dx(D direction);
    abstract int dz(D direction);
    abstract P relative(P p, D direction);
    abstract P above(P p, int dy);
    abstract D facing(W world, P door);
    abstract boolean loaded(W world, int x, int z);
    abstract double startingHeight(W world, P pos);
    abstract boolean clear(W world, P p, double from, double to);
    abstract double feet(W world, P pos);
    abstract boolean doorBothers(W world, P p, D direction, boolean enters);
    abstract boolean doorHome(W world, P p, Set<P> home);

    final Breach.Result search(W world3, P borya, Set<P> home, List<P> angry2, int falls, Set<P> past) {
        if (home.isEmpty()) {
            return answer(Breach.Kind.CLOSES, null, null, 0);
        }

        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int y0 = Integer.MAX_VALUE;
        int y1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;

        for (P p : home) {
            x0 = Math.min(x0, x(p));
            x1 = Math.max(x1, x(p));
            y0 = Math.min(y0, y(p));
            y1 = Math.max(y1, y(p));
            z0 = Math.min(z0, z(p));
            z1 = Math.max(z1, z(p));
        }

        int[] bound = new int[]{x0 - STREET, x1 + STREET, y0 - STREET, y1 + STREET, z0 - STREET, z1 + STREET};
        Long2IntOpenHashMap price = new Long2IntOpenHashMap();
        price.defaultReturnValue(Integer.MAX_VALUE);
        Long2LongOpenHashMap fromWhere = new Long2LongOpenHashMap();
        Long2DoubleOpenHashMap feet = new Long2DoubleOpenHashMap();
        LongOpenHashSet ready = new LongOpenHashSet();
        LongArrayFIFOQueue queue = new LongArrayFIFOQueue();
        long startN = pack(borya);
        price.put(startN, 0);
        feet.put(startN, startingHeight(world3, borya));
        queue.enqueue(startN);

        while (!queue.isEmpty()) {
            long toward = queue.dequeueLong();
            if (ready.add(toward)) {
                P hereTo = unpack(toward);
                int ts = price.get(toward);
                if (ready.size() > CELL2 || street(world3, hereTo, bound, angry2)) {
                    return result(world3, toward, ts, fromWhere, home, ready.size(), price);
                }

                double feetHereTo = feet.get(toward);

                for (D move2 : horizontal()) {
                    if (!doorBothers(world3, hereTo, move2, true)) {
                        P column = relative(hereTo, opposite(move2));

                        for (int dy = -1; dy <= falls + 1 && (dy < 2 || clear(world3, hereTo, feetHereTo, y(hereTo) + dy + GROWTH)); dy++) {
                            P fromThere = above(column, dy);
                            long o = pack(fromThere);
                            if (!ready.contains(o) && !past.contains(fromThere)) {
                                double feetFromThere;
                                if (feet.containsKey(o)) {
                                    feetFromThere = feet.get(o);
                                } else {
                                    feetFromThere = feet(world3, fromThere);
                                    feet.put(o, feetFromThere);
                                }

                                if (!Double.isNaN(feetFromThere)) {
                                    double h = feetHereTo - feetFromThere;
                                    if (!(h > JUMP)
                                        && (!(h > STEP2) || clear(world3, fromThere, feetFromThere, feetHereTo + GROWTH))
                                        && !(-h > falls)
                                        && (!(-h > STEP2) || clear(world3, hereTo, feetHereTo, feetFromThere + GROWTH))
                                        && !doorBothers(world3, fromThere, move2, false)) {
                                        int newName = ts + (doorHome(world3, fromThere, home) ? 1 : 0);
                                        if (newName < price.get(o)) {
                                            price.put(o, newName);
                                            fromWhere.put(o, toward);
                                            if (newName == ts) {
                                                queue.enqueueFirst(o);
                                            } else {
                                                queue.enqueue(o);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return answer(Breach.Kind.CLOSES, null, null, ready.size());
    }

    private Breach.Result result(W world3, long end, int price, Long2LongOpenHashMap fromWhere, Set<P> home, int cell2, Long2IntOpenHashMap PRICE) {
        if (price == 0) {
            return answer(Breach.Kind.HOLE, null, null, cell2);
        }

        long toward = end;

        while (fromWhere.containsKey(toward)) {
            P where = unpack(toward);
            P fromInside = doorHome(world3, where, home) ? fromInside(world3, where, home, PRICE) : null;
            if (fromInside != null) {
                return answer(Breach.Kind.DOOR, where, fromInside, cell2);
            }

            toward = fromWhere.get(toward);
        }

        return answer(Breach.Kind.HOLE, null, null, cell2);
    }

    private P fromInside(W world3, P door, Set<P> home, Long2IntOpenHashMap PRICE) {
        D along = facing(world3, door);
        int own2 = PRICE.get(pack(door));
        P best = null;
        int cheaper = own2;

        for (P nearby : java.util.Arrays.asList(relative(door, along), relative(door, opposite(along)))) {
            int ts = PRICE.get(pack(nearby));
            if (home.contains(nearby) && ts < cheaper) {
                cheaper = ts;
                best = nearby;
            }
        }

        return best;
    }

    private boolean street(W world3, P where, int[] bound, List<P> angry2) {
        int x = x(where);
        int y = y(where);
        int z = z(where);
        if (x >= bound[0] && x <= bound[1] && y >= bound[2] && y <= bound[3] && z >= bound[4] && z <= bound[5]) {
            for (P z2 : angry2) {
                if (Math.abs(x - x(z2)) <= 1 && Math.abs(z - z(z2)) <= 1 && Math.abs(y - y(z2)) <= 2) {
                    return true;
                }
            }

            for (D toward : horizontal()) {
                if (!loaded(world3, (x + dx(toward)) >> 4, (z + dz(toward)) >> 4)) {
                    return true;
                }
            }

            return false;
        } else {
            return true;
        }
    }

}
