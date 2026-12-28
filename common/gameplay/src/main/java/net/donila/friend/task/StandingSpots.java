package net.donila.friend.task;

import java.util.function.DoubleSupplier;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;

/** Probe loaded columns only. Test intervening cells before taking a long or diagonal sidestep. */
abstract class StandingSpots<W, P> {
    private static final int[][] ASIDE = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    abstract P pos(int x, int y, int z);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract boolean inBounds(W world, int y);
    abstract boolean stands(W world, P p, double height);
    abstract boolean even(W world, P p, double floor, double height);
    abstract double distance(P p, P from);

    final P wanderFrom(W level, Spots.Columns columns, double ox, int oy, double oz, double height,
                       double px, double py, double pz, double least, double most, double room,
                       int tries, int span, DoubleSupplier random) {
        for (int attempt = 0; attempt < tries; attempt++) {
            double angle = random.getAsDouble() * Math.PI * 2.0;
            double reach = least + random.getAsDouble() * (most - least);
            int x = (int) Math.floor(ox + Math.cos(angle) * reach);
            int z = (int) Math.floor(oz + Math.sin(angle) * reach);
            double flat = Math.hypot(x + 0.5 - ox, z + 0.5 - oz);
            double dx = x + 0.5 - px, dz = z + 0.5 - pz;
            if (flat < least || flat > most || Math.hypot(dx, dz) > room || !columns.loaded(x, z)) continue;
            P spot = floorAt(level, x, z, oy, span, span, height);
            if (spot == null) continue;
            double dy = y(spot) - py;
            if (Math.sqrt(dx * dx + dy * dy + dz * dz) <= room) return spot;
        }
        return null;
    }

    final P nearest(W level, Spots.Columns columns, P centre, int inner, int outer, int down, int up,
                    P from, double height, Predicate<P> fit) {
        P best = null;
        double closest = Double.MAX_VALUE;
        for (int dx = -outer; dx <= outer; dx++) {
            for (int dz = -outer; dz <= outer; dz++) {
                int flat = dx * dx + dz * dz;
                if (flat < inner * inner || flat > outer * outer) continue;
                int x = x(centre) + dx, z = z(centre) + dz;
                if (!columns.loaded(x, z)) continue;
                P spot = floorAt(level, x, z, y(centre), down, up, height);
                if (spot == null) continue;
                double away = distance(spot, from);
                if (away < closest && fit.test(spot)) {
                    closest = away;
                    best = spot;
                }
            }
        }
        return best;
    }

    final P asideFrom(W level, Spots.Columns columns, P here, double floor, double height, IntUnaryOperator random) {
        int[] order = new int[ASIDE.length];
        for (int i = 0; i < order.length; i++) order[i] = i;
        for (int i = order.length - 1; i > 0; i--) {
            int j = random.applyAsInt(i + 1);
            int swap = order[i];
            order[i] = order[j];
            order[j] = swap;
        }
        for (int index : order) {
            int dx = ASIDE[index][0], dz = ASIDE[index][1];
            if (dx != 0 && dz != 0) {
                if (!clear(level, columns, here, dx, 0, floor, height)
                    || !clear(level, columns, here, 0, dz, floor, height)) continue;
            } else if ((Math.abs(dx) == 2 || Math.abs(dz) == 2)
                    && !clear(level, columns, here, dx / 2, dz / 2, floor, height)) continue;
            if (clear(level, columns, here, dx, dz, floor, height)) return pos(x(here) + dx, y(here), z(here) + dz);
        }
        return null;
    }

    private boolean clear(W level, Spots.Columns columns, P here, int dx, int dz, double floor, double height) {
        int x = x(here) + dx, z = z(here) + dz;
        return columns.loaded(x, z) && even(level, pos(x, y(here), z), floor, height);
    }

    final P floorAt(W level, int x, int z, int y, int down, int up, double height) {
        for (int step = 0; step <= Math.max(down, up); step++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                if (step == 0 && sign > 0) continue;
                int dy = step * sign;
                if (dy < -down || dy > up || !inBounds(level, y + dy)) continue;
                P feet = pos(x, y + dy, z);
                if (stands(level, feet, height)) return feet;
            }
        }
        return null;
    }
}
