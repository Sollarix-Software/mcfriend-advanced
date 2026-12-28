package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

/** Home storage search and bounded flood fill to avoid hunting penned animals. */
abstract class FoodSearch<W, B, D> {
    private static final int HOME_RADIUS = 24;
    enum Cell { OPEN, FENCE, BLOCKED, UNKNOWN }

    abstract Iterable<B> positions(int left, int bottom, int back, int right, int top, int front);
    abstract boolean storage(W world, B pos);
    abstract boolean hasFood(W world, HomeMemory.Home home, B pos);
    abstract double distanceSquared(BoryaEntity who, B pos);
    abstract B copy(B pos);
    abstract Iterable<D> horizontal();
    abstract B offset(B pos, D direction);
    abstract int x(B pos);
    abstract int z(B pos);
    abstract int manhattan(B a, B b);
    abstract Cell cell(W world, B pos);

    static <P> P nearestPlayer(Iterable<P> players, boolean limitRange,
                               java.util.function.Predicate<P> eligible,
                               java.util.function.ToDoubleFunction<P> distanceSquared) {
        P nearest = null;
        double best = limitRange ? 64.0 * 64.0 : Double.MAX_VALUE;
        for (P player : players) {
            if (!eligible.test(player)) continue;
            double distance = distanceSquared.applyAsDouble(player);
            if (limitRange ? distance <= best : distance < best) {
                nearest = player;
                best = distance;
            }
        }
        return nearest;
    }

    final B nearestFood(BoryaEntity who, W world, int radius) {
        HomeMemory.Home home = who.home().home();
        if (home == null || Math.hypot(who.getX() - home.x(), who.getZ() - home.z()) > radius + HOME_RADIUS) {
            return null;
        }
        int cx = (int)Math.floor(home.x());
        int cz = (int)Math.floor(home.z());
        B best = null;
        double nearest = (double)radius * radius;
        for (B pos : positions(cx - HOME_RADIUS, home.lower() - 1, cz - HOME_RADIUS,
                               cx + HOME_RADIUS, home.top() + 1, cz + HOME_RADIUS)) {
            if (!storage(world, pos)) continue;
            double distance = distanceSquared(who, pos);
            if (distance > nearest || !hasFood(world, home, pos)) continue;
            best = copy(pos);
            nearest = distance;
        }
        return best;
    }

    final boolean enclosed(W world, B start) {
        ArrayDeque<B> queue = new ArrayDeque<>();
        Set<B> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        boolean fence = false;
        int checked = 0;
        while (!queue.isEmpty()) {
            B pos = queue.removeFirst();
            if (Math.abs(x(pos) - x(start)) > 16 || Math.abs(z(pos) - z(start)) > 16 || ++checked > 400) {
                return false;
            }
            for (D direction : horizontal()) {
                B next = offset(pos, direction);
                if (!seen.add(next)) continue;
                switch (cell(world, next)) {
                    case UNKNOWN: return true;
                    case FENCE: fence = true; break;
                    case OPEN: queue.addLast(next); break;
                    case BLOCKED: break;
                }
            }
        }
        return fence;
    }
}
