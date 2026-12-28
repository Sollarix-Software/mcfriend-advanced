package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.move.Carved;

/** A removal must leave both a reachable landing and a route back. */
abstract class RemovalReach<W,P,D,V> extends StructureRemoval<W,P,D> {
    abstract P foot(V point, double delta);
    abstract double height(V point);
    abstract boolean standsOn(Carved map, P p, double growth);
    abstract boolean burning(W world, P p);
    abstract double range(V point, P p);
    abstract boolean clearRay(W world, V eyes, P target, double x, double y, double z);

    private P turnsOut(W world3, V feet, P b, double growth) {
        P there = foot(feet, 0.01);
        if (!foot(feet, -0.01).equals(b)) {
            return there;
        }

        Carved kind = without(world3, b);
        P toward = b;

        for (int i = 0; i <= 3 && !standsOn(kind, toward, growth); i++) {
            toward = offset(toward, 0, -1, 0);
        }

        return toward;
    }

    final boolean may(W world3, V feet, V eye2, P b, Set<P> willReach) {
        if (range(eye2, b) > 4.5) {
            return false;
        } else if (willReach != null && !willReach.contains(turnsOut(world3, feet, b, height(eye2) - height(feet) + 0.2))) {
            return false;
        } else {
            return foot(feet, -0.01).equals(b)
                ? falls(world3, b) <= 3
                : (height(feet) <= y(b) + 1.01 || willReach != null) && saw22(world3, eye2, b);
        }
    }

    private boolean saw22(W world3, V eye2, P b) {
        double[] toward = new double[]{0.05, 0.5, 0.95};

        for (double x : toward) {
            for (double y : toward) {
                for (double z : toward) {
                    if ((x == 0.5 ? 0 : 1) + (y == 0.5 ? 0 : 1) + (z == 0.5 ? 0 : 1) != 2) {
                        if (clearRay(world3, eye2, b, x, y, z)) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    private int falls(W world3, P b) {
        for (int i = 1; i <= 4; i++) {
            P toward = offset(b, 0, -i, 0);
            if (burning(world3, toward)) {
                return Integer.MAX_VALUE;
            }

            if (collision(world3, toward)) {
                return i;
            }
        }

        return 4;
    }
}
