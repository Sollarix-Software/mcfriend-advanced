package net.donila.friend.wood;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Harvest safety rules shared by vanilla trunks and Dynamic Trees. */
abstract class TreeSurvey<P, D, S> {
    abstract P pos(int x, int y, int z);
    abstract P unpack(long key);
    abstract long pack(P pos);
    abstract int x(P pos);
    abstract int y(P pos);
    abstract int z(P pos);
    abstract P offset(P pos, int x, int y, int z);
    abstract P relative(P pos, D side);
    abstract D[] directions();
    abstract String describe(P pos);
    abstract S state(P pos);
    abstract boolean loaded(P pos);
    abstract boolean same(P pos);
    abstract boolean unsupported(P pos);
    abstract boolean placed(P pos);
    abstract boolean grown(P pos);
    abstract long[] nearby(P center, int radius);
    abstract boolean structure(P pos);
    abstract boolean trunk(P pos);
    abstract boolean replaceable(S state);
    abstract boolean vegetation(S state);
    abstract boolean ground(S state);
    abstract boolean fluid(S state);

    private boolean building(S s) {
        return !air(s) && !vegetation(s) && !replaceable(s) && !ground(s) && !fluid(s);
    }
    abstract boolean torch(S state);
    abstract boolean sapling(S state);
    abstract boolean air(S state);
    abstract boolean aliveLeaf(S state);
    abstract boolean leaves(S state);
    abstract boolean hive(S state);
    abstract Iterable<P> box(int x0, int y0, int z0, int x1, int y1, int z1);
    abstract Trees.Tree result(P lower, List<P> logs, boolean giant, boolean yours);

    final Trees.Tree inspect(P log, StringBuilder whySo, boolean begun, boolean dynamic) {
        if (!trunk(log)) {
            return refusal(whySo, dynamic ? "не основание Dynamic Trees" : "не бревно");
        }
        if (dynamic) {
            List<P> base = java.util.Collections.singletonList(log);
            if (placed(log) || inBuilding(base) || hiveNearby(base)) {
                return refusal(whySo, "основание дерева защищено");
            }
            for (D side : directions()) {
                P neighbor = relative(log, side);
                if (placed(neighbor) && !torch(state(neighbor))) {
                    return refusal(whySo, "к основанию прижат блок игрока");
                }
            }
            return result(base.get(0), base, false, grown(log));
        }
        LongOpenHashSet saw = new LongOpenHashSet();
        ArrayDeque<P> queue = new ArrayDeque<>();
        List<P> log2 = new ArrayList<>();
        queue.add(log);
        saw.add(pack(log));

        while (!queue.isEmpty()) {
            P b = queue.poll();
            log2.add(b);
            if (log2.size() > 400) {
                return refusal(whySo, "брёвен больше 400 — не дерево");
            }

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        P with = offset(b, dx, dy, dz);
                        if (Math.abs(x(with) - x(log)) <= 12
                            && Math.abs(z(with) - z(log)) <= 12
                            && saw.add(pack(with))
                            && loaded(with)
                            && same(with)) {
                            queue.add(with);
                        }
                    }
                }
            }
        }

        log2.sort(Comparator.<P>comparingInt(b -> y(b)).thenComparingInt(b -> x(b)).thenComparingInt(b -> z(b)));
        P lower = log2.get(0);
        boolean hangs = unsupported(lower);
        boolean your = false;
        int foliage = 0;

        for (P b : log2) {
            if (placed(b)) {
                return refusal(whySo, "бревно поставил игрок: " + describe(b));
            }

            your |= grown(b);

            for (D toward : directions()) {
                P with = relative(b, toward);
                if (placed(with) && !sapling(state(with)) && !torch(state(with))) {
                    return refusal(whySo, "к дереву прижат блок игрока: " + describe(with));
                }

                if (aliveLeaf(state(with))) {
                    foliage++;
                }
            }
        }

        if (foliage < 4 && !begun) {
            return refusal(whySo, hangs ? "ствол не на земле, живой листвы " + foliage + " — остатки" : "живой листвы у брёвен " + foliage + " — не дерево");
        }

        P onPrepCrown = yourOnPrepCrown(log2);
        if (onPrepCrown != null) {
            return refusal(whySo, "на кроне твоя постройка: " + describe(onPrepCrown));
        }

        if (inBuilding(log2) && touchesBuilding(log2)) {
            return refusal(whySo, "в постройке игры");
        }

        if (hiveNearby(log2)) {
            return refusal(whySo, "рядом улей");
        }

        boolean giant = false;

        for (P b : log2) {
            if (y(b) > y(lower) + 3) {
                break;
            }

            if (same(offset(b, 1, 0, 0)) && same(offset(b, 0, 0, 1)) && same(offset(b, 1, 0, 1))) {
                giant = true;
                lower = b;
                break;
            }
        }

        return result(lower, java.util.Collections.unmodifiableList(log2), giant, your);
    }

    private P yourOnPrepCrown(List<P> log2) {
        int x0 = Integer.MAX_VALUE;
        int y0 = Integer.MAX_VALUE;
        int z0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int y1 = Integer.MIN_VALUE;
        int z1 = Integer.MIN_VALUE;
        LongOpenHashSet own = new LongOpenHashSet();

        for (P b : log2) {
            x0 = Math.min(x0, x(b));
            y0 = Math.min(y0, y(b));
            z0 = Math.min(z0, z(b));
            x1 = Math.max(x1, x(b));
            y1 = Math.max(y1, y(b));
            z1 = Math.max(z1, z(b));
            own.add(pack(b));
        }

        int d3 = 7;
        P center = pos((x0 + x1) / 2, (y0 + y1) / 2, (z0 + z1) / 2);
        int radius = Math.max(Math.max(x1 - x0, y1 - y0), z1 - z0) / 2 + d3 + 1;

        for (long toward : nearby(center, radius)) {
            P your = unpack(toward);
            if (x(your) >= x0 - d3
                && x(your) <= x1 + d3
                && y(your) >= y0 - d3
                && y(your) <= y1 + d3
                && z(your) >= z0 - d3
                && z(your) <= z1 + d3) {
                S s = state(your);
                if (!air(s) && !sapling(s) && !torch(s)) {
                    for (D sides : directions()) {
                        P with = relative(your, sides);
                        if (!placed(with) && aliveLeaf(state(with)) && hold(with, own)) {
                            return your;
                        }
                    }
                }
            }
        }

        return null;
    }

    private boolean hold(P leaf, LongOpenHashSet own) {
        LongOpenHashSet saw = new LongOpenHashSet();
        ArrayDeque<P> queue = new ArrayDeque<>();
        ArrayDeque<Integer> step = new ArrayDeque<>();
        saw.add(pack(leaf));
        queue.add(leaf);
        step.add(0);

        while (!queue.isEmpty()) {
            P b = queue.poll();
            int step2 = step.poll();

            for (D sides : directions()) {
                P with = relative(b, sides);
                if (own.contains(pack(with))) {
                    return true;
                }

                if (step2 + 1 < 6 && saw.add(pack(with)) && loaded(with) && leaves(state(with))) {
                    queue.add(with);
                    step.add(step2 + 1);
                }
            }
        }

        return false;
    }

    private Trees.Tree refusal(StringBuilder whySo, String what) {
        if (whySo != null) {
            whySo.setLength(0);
            whySo.append(what);
        }

        return null;
    }

    private boolean inBuilding(List<P> log2) {
        for (P b : log2) {
            if (structure(b)) {
                return true;
            }
        }

        return false;
    }

    private boolean touchesBuilding(List<P> log2) {
        for (P b : log2) {
            for (D toward : directions()) {
                if (building(state(relative(b, toward)))) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean hiveNearby(List<P> log2) {
        P lower = log2.get(0);
        P top = log2.get(log2.size() - 1);
        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;

        for (P b : log2) {
            x0 = Math.min(x0, x(b));
            x1 = Math.max(x1, x(b));
            z0 = Math.min(z0, z(b));
            z1 = Math.max(z1, z(b));
        }

        for (P with : box(x0 - 4 - 2, y(lower) - 1, z0 - 4 - 2, x1 + 4 + 2, y(top) + 4, z1 + 4 + 2)) {
            if (loaded(with) && hive(state(with))) {
                return true;
            }
        }

        return false;
    }

    static final double REACH = 4.0;
    static final double VERTICAL_REACH = 3.0;

    static <P> int remaining(List<P> logs, java.util.function.Predicate<P> present) {
        int count = 0;
        for (P log : logs) if (present.test(log)) count++;
        return count;
    }

    static <P, Box> Box bounds(P origin, List<P> logs, java.util.function.Function<P, Box> block,
                               java.util.function.BinaryOperator<Box> merge) {
        Box result = block.apply(origin);
        for (P log : logs) result = merge.apply(result, block.apply(log));
        return result;
    }
}
