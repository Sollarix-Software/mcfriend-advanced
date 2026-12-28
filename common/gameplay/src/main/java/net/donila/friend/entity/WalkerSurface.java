package net.donila.friend.entity;

import net.donila.friend.move.Moves;

/** Geometry of the start, surface exit and fallback destination. Immutable positions
 * are retained when a Minecraft iterator reuses a single mutable cursor. */
abstract class WalkerSurface<W, P, D, S> {
    final boolean underGround(W level, P feet) {
        int top = surface(level, feet);
        for (int h = y(feet) + 2; h < top; h++) {
            S above = state(level, at(x(feet), h, z(feet)));
            if (natural(above) && !leaves(above)) return h < terrain(level, feet);
        }
        return false;
    }

    private boolean clear(W level, P cell) {
        S block = state(level, cell);
        return leaves(block) || !solid(block) && !fluid(block);
    }

    final boolean inWell(W level, P feet) {
        if (surface(level, feet) > y(feet) + 2) return false;
        for (D side : horizontal()) {
            P next = relative(feet, side);
            P upper = above(next);
            boolean higher = clear(level, upper) && clear(level, above(upper));
            if (clear(level, next) && clear(level, upper) && !underGround(level, next)
                || higher && !underGround(level, upper)) return false;
        }
        return true;
    }

    final boolean choice(W level, P feet) {
        return !underGround(level, feet) && !inWell(level, feet);
    }

    final P surfaceTarget(W level, P feet, boolean edge) {
        int h = Integer.MAX_VALUE;
        if (edge) {
            for (D side : horizontal()) h = Math.min(h, surface(level, relative(feet, side)));
        } else {
            h = surface(level, feet);
        }
        return at(x(feet), h, z(feet));
    }

    final boolean distant(P from, P to) {
        long dx = (long)x(from) - x(to);
        long dz = (long)z(from) - z(to);
        return dx * dx + dz * dz > 40000L;
    }

    final P support(W world, WalkerEntity who, double height) {
        int y = (int)Math.floor(who.getY() + 0.01);
        P best = null;
        double nearest = Double.MAX_VALUE;
        int minX = (int)Math.floor(who.getBoundingBox().minX + 0.001);
        int minZ = (int)Math.floor(who.getBoundingBox().minZ + 0.001);
        int maxX = (int)Math.floor(who.getBoundingBox().maxX - 0.001);
        int maxZ = (int)Math.floor(who.getBoundingBox().maxZ - 0.001);
        // An invalid box outside the world must not wrap a loop counter.
        if (maxX == Integer.MAX_VALUE || maxZ == Integer.MAX_VALUE) return null;
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int dy = 0; dy >= -1; dy--) {
                    P cell = at(x, y + dy, z);
                    if (!standable(world, cell, height) || Math.abs(floor(world, cell) - who.getY()) > 0.05) continue;
                    double dx = x + 0.5 - who.getX();
                    double dz = z + 0.5 - who.getZ();
                    if (dx * dx + dz * dz < nearest) {
                        nearest = dx * dx + dz * dz;
                        best = cell;
                    }
                }
            }
        }
        return best;
    }

    final P standing(W world, WalkerEntity who, P feet) {
        double height = who.body().height();
        if (standable(world, feet, height)) return feet;
        if (standable(world, above(feet), height)) return above(feet);
        if (!who.grounded() || who.inWater()) return feet;
        P support = support(world, who, height);
        return support != null ? support : feet;
    }

    private boolean blocked(W level, P cell, Moves.Digging digs) {
        S state = state(level, cell);
        return collision(level, cell, state) && (!digs.allowed() || !breakable(level, cell, state) || !lets(digs, cell, state));
    }

    final P standIn(W level, WalkerEntity who, P goal) {
        if (goal == null || !loaded(level, goal)) return goal;
        Moves.Body body = who.body();
        if (standable(level, goal, body.height())) return goal;
        P head = above(goal);
        if (!fluid(state(level, goal)) && !fluid(state(level, head))
            && !blocked(level, goal, body.digging()) && !blocked(level, head, body.digging())) return goal;
        P best = null;
        double bestGap = Double.MAX_VALUE;
        boolean bestSafe = false;
        for (P cell : between(at(x(goal) - 2, y(goal) - 3, z(goal) - 2), at(x(goal) + 2, y(goal) + 2, z(goal) + 2))) {
            if (!standable(level, cell, body.height()) || body.fearsWater() && wet(level, cell)) continue;
            boolean safe = !thorns(level, cell);
            double distance = square(cell, goal);
            if (best == null || safe && !bestSafe || safe == bestSafe &&
                    (distance < bestGap || distance == bestGap && y(cell) < y(best))) {
                best = copy(cell);
                bestGap = distance;
                bestSafe = safe;
            }
        }
        return best == null ? goal : best;
    }

    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P at(int x, int y, int z);
    abstract P above(P p);
    abstract P copy(P p);
    abstract P relative(P p, D side);
    abstract Iterable<D> horizontal();
    abstract Iterable<P> between(P a, P b);
    abstract double square(P a, P b);
    abstract int surface(W w, P p);
    abstract int terrain(W w, P p);
    abstract boolean loaded(W w, P p);
    abstract S state(W w, P p);
    abstract boolean natural(S state);
    abstract boolean solid(S state);
    abstract boolean fluid(S state);
    abstract boolean leaves(S state);
    abstract boolean collision(W w, P p, S state);
    abstract boolean breakable(W w, P p, S state);
    abstract boolean lets(Moves.Digging digs, P p, S state);
    abstract boolean standable(W w, P p, double height);
    abstract double floor(W w, P p);
    abstract boolean wet(W w, P p);
    abstract boolean thorns(W w, P p);
}
