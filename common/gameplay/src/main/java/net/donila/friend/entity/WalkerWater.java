package net.donila.friend.entity;

import java.util.function.DoublePredicate;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;

/** Measure the water column and project currents onto the next route segment. */
abstract class WalkerWater<C, F, V> {
    abstract C cursor();
    abstract F sample(C at, int x, int y, int z);
    abstract boolean water(F fluid);
    abstract float height(F fluid, C at);
    abstract V current(F fluid, C at);
    abstract V zero();
    abstract V add(V a, V b);
    abstract V scale(V v, double k);
    abstract V normalize(V v);
    abstract double length(V v);
    abstract double squared(V v);
    abstract double dot(V a, V b);
    abstract V vector(double x, double y, double z);
    abstract void push(V v);
    abstract V measuredFlow();
    abstract double measuredDepth();

    final boolean update(WalkerEntity who, double speed, DoublePredicate vanilla, Runnable shallow) {
        boolean thin = Moves.WATER_REPAIRS && measuredDepth() < 0.3;
        boolean touching;
        if (thin) {
            touching = vanilla.test(0.0);
        } else if (Moves.FLOW_ALONG_MOVE) {
            V pushed = measuredFlow();
            touching = vanilla.test(0.0);
            V along = touching && squared(pushed) > 1.0E-10 ? alongMove(who) : null;
            if (along != null) push(scale(along, dot(pushed, along) * Moves.SHARE_FLOW));
        } else {
            touching = vanilla.test(speed * Math.min(1.0, Moves.SHARE_FLOW));
        }
        if (touching && thin) {
            shallow.run();
            return false;
        }
        return touching;
    }

    final double depth(int x, int z, int lower, int upper) {
        C at = cursor();
        double top = Double.NEGATIVE_INFINITY;
        for (int y = lower; y <= upper; y++) {
            F fluid = sample(at, x, y, z);
            if (water(fluid)) top = Math.max(top, y + height(fluid, at));
        }
        if (top == Double.NEGATIVE_INFINITY) return 0.0;
        for (int y = lower; y >= lower - 2; y--) {
            if (!water(sample(at, x, y, z))) {
                return y == lower ? Math.max(0.0, top - (lower + 1.0)) : top - (y + 1.0);
            }
        }
        return 2.0;
    }

    final V flow(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, double feet) {
        C at = cursor();
        V sum = zero();
        int cells = 0;
        double depth = 0.0;
        for (int x = minX; x < maxX; x++) {
            for (int y = minY; y < maxY; y++) {
                for (int z = minZ; z < maxZ; z++) {
                    F fluid = sample(at, x, y, z);
                    if (!water(fluid)) continue;
                    double top = y + height(fluid, at);
                    if (top < feet) continue;
                    depth = Math.max(top - feet, depth);
                    V flow = current(fluid, at);
                    sum = add(sum, depth < 0.4 ? scale(flow, depth) : flow);
                    cells++;
                }
            }
        }
        return cells == 0 || length(sum) <= 0.0 ? zero() : scale(normalize(scale(sum, 1.0 / cells)), 0.014);
    }

    final V alongMove(WalkerEntity who) {
        if (who.route.isEmpty() || who.step >= who.route.size()) return null;
        Move move = who.route.move(who.step);
        double x = move.to().getX() - move.from().getX();
        double z = move.to().getZ() - move.from().getZ();
        double length = Math.sqrt(x * x + z * z);
        if (length < 1.0E-6) {
            int y = move.to().getY() - move.from().getY();
            return y == 0 ? null : vector(0.0, Math.signum(y), 0.0);
        }
        return vector(x / length, 0.0, z / length);
    }
}
