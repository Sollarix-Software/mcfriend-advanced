package net.donila.friend.move;

import java.util.List;
import java.util.function.ToDoubleFunction;

final class ThreatDistance {
    static final double RADIUS = 16.0;
    static final double BEHIND_BLOCK = 2.0;
    private ThreatDistance() {}

    static <V> double nearest(List<V> points, int x, int z, ToDoubleFunction<V> px, ToDoubleFunction<V> pz) {
        double best = Double.MAX_VALUE;
        for (V point : points) {
            double gap = Math.hypot(x + 0.5 - px.applyAsDouble(point), z + 0.5 - pz.applyAsDouble(point));
            if (gap < best) best = gap;
        }
        return best;
    }

    static double cost(double distance, double walkCost) {
        return distance >= RADIUS ? 0.0 : (RADIUS - distance) * BEHIND_BLOCK * walkCost;
    }
}
