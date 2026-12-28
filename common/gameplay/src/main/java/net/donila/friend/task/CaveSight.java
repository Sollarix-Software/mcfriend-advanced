package net.donila.friend.task;

import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;

/** Visibility, underground lighting and signs of liquid beyond a cave wall. */
abstract class CaveSight<L, P, F, V, C extends P, U, S> {
    abstract P foot(BoryaEntity who);
    abstract L world(BoryaEntity who);
    abstract boolean here(U player, L world);
    abstract V eye(BoryaEntity who);
    abstract V eyes(U player);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P offset(P p, int dx, int dy, int dz);
    abstract P above(P p);
    abstract P below(P p);
    abstract F[] directions();
    abstract P side(P p, F f);
    abstract V normal(F f);
    abstract Iterable<P> between(P min, P max);
    abstract S state(L world, P p);
    abstract boolean clear(L world, P p);
    abstract boolean air(S s);
    abstract boolean dry(S s);
    abstract boolean impermeable(S s);
    abstract boolean full(L world, P p, S s);
    abstract boolean lava(L world, P p);
    abstract boolean water(L world, P p);
    abstract boolean waterlogged(S s);
    abstract V point(P p, double dy);
    abstract V toward(V v, V dir, double scale);
    abstract V difference(V a, V b);
    abstract double dot(V a, V b);
    abstract double length(V v);
    abstract double distance(V a, V b);
    abstract double squared(V a, V b);
    abstract C cursor();
    abstract void interpolate(C at, V a, V b, double t);
    abstract boolean visible(L world, BoryaEntity who, V a, V b);
    abstract boolean visibleToPlayer(L world, U player, V a, V b);
    abstract int blockLight(L world, P p);
    abstract int skyLight(L world, P p);

    final P dripped(L world, BoryaEntity who, boolean hot, Set<P> seen) {
        P feet = foot(who);
        V eyes = eye(who);
        P best = null;
        double nearest = Double.MAX_VALUE;
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                for (int dy = 1; dy <= 8; dy++) {
                    P ceiling = offset(feet, dx, dy, dz);
                    if (seen.contains(ceiling)) continue;
                    S roof = state(world, ceiling);
                    if (air(roof) || !dry(roof) || impermeable(roof) || !full(world, ceiling, roof)) continue;
                    P source = above(ceiling);
                    if (!(hot ? lava(world, source) : water(world, source))) continue;
                    P under = below(ceiling);
                    S space = state(world, under);
                    if (!dry(space) || full(world, under, space)) continue;
                    V drip = point(ceiling, -0.05);
                    double far = squared(drip, eyes);
                    if (far < nearest && visible(world, who, eyes, drip)) {
                        nearest = far;
                        best = ceiling;
                    }
                }
            }
        }
        return best;
    }

    final boolean lavaYouDatSaw(L world, BoryaEntity who, U player) {
        return player != null && here(player, world) && lavaNearby(world, who, player);
    }

    final boolean lavaBehindWall(L world, BoryaEntity who) {
        return lavaNearby(world, who, null);
    }

    private boolean lavaNearby(L world, BoryaEntity who, U player) {
        P feet = foot(who);
        V eyes = eye(who);
        V observer = player == null ? eyes : eyes(player);
        for (P p : between(offset(feet, -8, -8, -8), offset(feet, 8, 8, 8))) {
            if (!lava(world, p) || !air(state(world, above(p))) || distance(point(p, 0.5), eyes) > 8.0) continue;
            if (player == null) {
                if (!visible(world, who, eyes, point(above(p), 0.5))) return true;
            } else if (visibleToPlayer(world, player, observer, point(p, 0.95))) {
                return true;
            }
        }
        return false;
    }

    final boolean saw2(L world, BoryaEntity who, P ore) {
        V eyes = eye(who);
        for (F side : directions()) {
            S near = state(world, side(ore, side));
            if (!air(near) && !waterlogged(near)) continue;
            V dir = normal(side);
            V face = toward(point(ore, 0.5), dir, 0.5);
            V toEye = difference(eyes, face);
            if (dot(toEye, dir) <= 0.0 || length(toEye) > 16.0) continue;
            V outside = toward(face, dir, 0.05);
            if (visible(world, who, eyes, outside) && !lavaOnPrepRay(world, eyes, outside)) return true;
        }
        return false;
    }

    static int samples(double distance) {
        return Math.max(1, (int)Math.ceil(distance / 0.2));
    }

    final boolean lavaOnPrepRay(L world, V from, V to) {
        int count = samples(distance(from, to));
        C cursor = cursor();
        for (int i = 1; i <= count; i++) {
            interpolate(cursor, from, to, (double)i / count);
            if (lava(world, cursor)) return true;
        }
        return false;
    }

    final boolean darkIn(L world, P p) {
        return Math.max(blockLight(world, p), skyLight(world, p)) <= 3;
    }

    final boolean dark(L world, P ore) {
        for (F side : directions()) {
            P near = side(ore, side);
            if (air(state(world, near)) && !darkIn(world, near)) return false;
        }
        return true;
    }

    static String relative(double height, double aside, java.util.function.BooleanSupplier topOpen) {
        if (height >= 3.0) return "наверху";
        if (height <= -2.0) return "внизу";
        if (height <= -0.5 && topOpen.getAsBoolean()) return aside <= 4.0 ? "под ногами" : "на полу";
        return "на стене";
    }

    final String where(BoryaEntity who, P ore) {
        double height = y(ore) + 0.5 - who.getY();
        double aside = Math.hypot(x(ore) + 0.5 - who.getX(), z(ore) + 0.5 - who.getZ());
        return relative(height, aside, () -> topOpens(world(who), ore));
    }

    final boolean topOpens(L world, P ore) { return clear(world, above(ore)); }

    final P nearest2(List<P> blocks, V target) {
        P best = blocks.get(0);
        for (P p : blocks) {
            if (squared(point(p, 0.5), target) < squared(point(best, 0.5), target)) best = p;
        }
        return best;
    }
}
