package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;

/** Test the reachable pocket with and without a wall block, including roof and water exits. */
abstract class WallSearch<W,P,F,M,U> {
    abstract P foot(BoryaEntity who);
    abstract P current(BoryaEntity who);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract long pack(P p);
    abstract P unpack(long p);
    abstract P freeze(P p);
    abstract P below(P p);
    abstract P above(P p,int h);
    abstract double squared(P a,P b);
    abstract F[] directions();
    abstract Iterable<F> horizontal();
    abstract P at(P p,F d);
    abstract boolean dry(W w,P p);
    abstract boolean water(W w,P p);
    abstract boolean clear(W w,P p,P skip);
    abstract P surface(W w,int x,int z);
    abstract Placed placed(W w);
    abstract boolean built(Placed mark,P p);
    abstract boolean air(W w,P p);
    abstract float strength(W w,P p);
    abstract P player(U u);
    abstract boolean spectator(U u);
    abstract Iterable<M> enemies(BoryaEntity who);
    abstract boolean living(M m);
    abstract double distance(M m,BoryaEntity who);
    abstract double range(M m,U u);
    abstract Iterable<P> area(P p,int r);
    abstract boolean hot(W w,P p);

    boolean adjacent(LongOpenHashSet tried, P block) {
        for (F side : directions()) {
            if (tried.contains(pack(at(block, side)))) return true;
        }
        return false;
    }

    P closes(W world3, BoryaEntity who, List<P> fresh) {
        P feet = foot(who);

        for (int i = fresh.size() - 1; i >= 0; i--) {
            P block = fresh.get(i);
            if (!clear(world3, block, null) && mayWithBreaks(world3, block) && closes2(world3, feet, block) == null) {
                return block;
            }
        }

        for (int i = fresh.size() - 1; i >= 0; i--) {
            P block = fresh.get(i);
            if (!clear(world3, block, null) && mayWithBreaks(world3, block) && squared(block, feet) <= 36.0) {
                return block;
            }
        }

        return null;
    }

    P next(W world3, BoryaEntity who) {
        P key = current(who);
        P feet = foot(who);
        if (key != null && mayWithBreaks(world3, key)) {
            return key;
        }

        LongOpenHashSet cell2 = closes2(world3, feet, null);
        if (cell2 == null) {
            return null;
        }

        Placed mark = placed(world3);
        LongOpenHashSet look2 = new LongOpenHashSet();
        List<P> your = new ArrayList<>();
        LongIterator var8 = cell2.iterator();

        while (var8.hasNext()) {
            long toward = var8.nextLong();
            P cell = unpack(toward);
            List<P> around = wall2(cell);
            around.add(below(cell));

            for (P with : around) {
                if (look2.add(pack(with)) && built(mark, with) && mayWithBreaks(world3, with)) {
                    your.add(with);
                }
            }
        }

        if (your.isEmpty()) {
            return null;
        }

        your.sort(Comparator.comparingDouble(withX -> squared(withX, feet)));

        for (P with : your.subList(0, Math.min(64, your.size()))) {
            if (closes2(world3, feet, with) == null) {
                return with;
            }
        }

        return your.get(0);
    }

    List<P> wall2(P cell) {
        List<P> around = new ArrayList<>(java.util.Collections.singleton(above(cell, 2)));

        for (F sides : horizontal()) {
            around.add(at(cell, sides));
            around.add(at(above(cell, 1), sides));
        }

        return around;
    }

    boolean mayDiggingOut(W world3, BoryaEntity who) {
        LongOpenHashSet cell2 = closes2(world3, foot(who), null);
        if (cell2 == null) {
            return false;
        }

        Placed mark = placed(world3);
        LongIterator var4 = cell2.iterator();

        while (var4.hasNext()) {
            long toward = var4.nextLong();

            for (P with : wall2(unpack(toward))) {
                if (!clear(world3, with, null) && !built(mark, with) && mayWithBreaks(world3, with)) {
                    return true;
                }
            }
        }

        return false;
    }

    P up(W world3, P feet) {
        P best = null;
        int better = 9;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    int x = x(feet) + dx * 5;
                    int z = z(feet) + dz * 5;
                    P place3 = surface(world3, x, z);
                    int difference = Math.abs(y(place3) - y(feet));
                    if (difference < better && dry(world3, place3) && dry(world3, below(place3))) {
                        better = difference;
                        best = place3;
                    }
                }
            }
        }

        return best;
    }

    P alongNearest(W world3, BoryaEntity who, P block) {
        LongOpenHashSet cell2 = closes2(world3, foot(who), null);
        P best = foot(who);
        if (cell2 != null) {
            double far = Double.MAX_VALUE;
            LongIterator var7 = cell2.iterator();

            while (var7.hasNext()) {
                long toward = var7.nextLong();
                P cell = unpack(toward);
                if (squared(cell, block) < far) {
                    far = squared(cell, block);
                    best = cell;
                }
            }
        }

        return best;
    }

    boolean mayWithBreaks(W world3, P where) {
        float durability = strength(world3, where);
        return !air(world3, where) && durability >= 0.0F && durability < 30.0F;
    }

    boolean inside(LongOpenHashSet cell2, U you) {
        return cell2 != null
            && you != null
            && !spectator(you)
            && (cell2.contains(pack(player(you))) || cell2.contains(pack(below(player(you)))));
    }

    boolean angryNearby(BoryaEntity who, U you) {
        for (M m : enemies(who)) {
            if (living(m) && (distance(m, who) <= 16.0 || you != null && range(m, you) <= 16.0)) {
                return true;
            }
        }

        return false;
    }

    boolean lavaBy(W world3, P where) {
        for (P with : area(where, 2)) {
            if (hot(world3, with)) {
                return true;
            }
        }

        return false;
    }

    public LongOpenHashSet closes2(W world3, P feet, P WITHOUT) {
        LongOpenHashSet saw = new LongOpenHashSet();
        return goAround(world3, feet, WITHOUT, saw, toward -> saw.size() > 800) != null ? null : saw;
    }

    boolean closesWithTop(W world3, LongOpenHashSet cell2, P block) {
        for (int h = 1; h <= 8; h++) {
            if (!clear(world3, above(block, h), null)) {
                return false;
            }
        }

        boolean above = false;
        LongIterator var4 = cell2.iterator();

        while (var4.hasNext()) {
            long toward = var4.nextLong();
            P roof = roof(world3, unpack(toward));
            if (roof == null) {
                return false;
            }

            above |= roof.equals(block);
        }

        return above;
    }

    P roof(W world3, P cell) {
        for (int h = 1; h <= 8; h++) {
            P above = above(cell, h);
            if (!clear(world3, above, null)) {
                return above;
            }
        }

        return null;
    }

    P outward(W world3, P feet, P hole, LongOpenHashSet pocket) {
        return goAround(world3, feet, null, new LongOpenHashSet(), toward -> {
            double dx = x(toward) - x(hole);
            double dz = z(toward) - z(hole);
            return !pocket.contains(pack(toward)) && dx * dx + dz * dz >= 25.0 && !clear(world3, below(toward), null) && dry(world3, toward);
        });
    }

    P goAround(W world3, P feet, P WITHOUT, LongOpenHashSet saw, Predicate<P> grip2) {
        ArrayDeque<P> queue = new ArrayDeque<>();
        queue.add(freeze(feet));
        saw.add(pack(feet));

        while (!queue.isEmpty() && saw.size() < 4096) {
            P toward = queue.poll();
            if (grip2.test(toward)) {
                return toward;
            }

            for (F sides : horizontal()) {
                P tr = at(toward, sides);
                if (clear(world3, tr, WITHOUT) && clear(world3, above(tr, 1), WITHOUT)) {
                    add(tr, saw, queue);
                } else if (clear(world3, above(toward, 2), WITHOUT) && clear(world3, above(tr, 1), WITHOUT) && clear(world3, above(tr, 2), WITHOUT)) {
                    add(above(tr, 1), saw, queue);
                }
            }

            if (clear(world3, below(toward), WITHOUT)) {
                add(below(toward), saw, queue);
            }

            if (water(world3, toward) && clear(world3, above(toward, 1), WITHOUT)) {
                add(above(toward, 1), saw, queue);
            }
        }

        return null;
    }

    void add(P where, LongOpenHashSet saw, ArrayDeque<P> queue) {
        if (saw.add(pack(where))) {
            queue.add(where);
        }
    }

}
