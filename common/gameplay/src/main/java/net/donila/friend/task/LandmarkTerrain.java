package net.donila.friend.task;

/** Local terrain sampling for cliffs, ravines, lava and large cave chambers. */
final class LandmarkTerrain {
    interface Floor<P> { P at(int x, int z); }
    interface Air { boolean at(int x, int y, int z); }

    private LandmarkTerrain() {}

    static <P> P canyon(Floor<P> floor) {
        P nearestBottom = cliff(floor);
        if (nearestBottom == null) {
            return null;
        }

        double sx = 0.0;
        double sz = 0.0;
        double sxx = 0.0;
        double szz = 0.0;
        double sxz = 0.0;
        int n = 0;

        for (int dx = -12; dx <= 12; dx++) {
            for (int dz = -12; dz <= 12; dz++) {
                if (dx * dx + dz * dz <= 144 && floor.at(dx, dz) != null) {
                    n++;
                    sx += dx;
                    sz += dz;
                    sxx += dx * dx;
                    szz += dz * dz;
                    sxz += dx * dz;
                }
            }
        }

        if (n < 12) {
            return null;
        }

        double mx = sx / n;
        double mz = sz / n;
        double a = sxx / n - mx * mx;
        double c = szz / n - mz * mz;
        double b = sxz / n - mx * mz;
        double TRACK = a + c;
        double root = Math.sqrt(Math.max(0.0, (a - c) * (a - c) / 4.0 + b * b));
        double l1 = TRACK / 2.0 + root;
        double l2 = TRACK / 2.0 - root;
        return !(l2 > 9.0) && !(l1 < 4.0 * Math.max(l2, 0.25)) ? nearestBottom : null;
    }

    static <P> P cliff(Floor<P> floor) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                P bottom = floor.at(dx, dz);
                if (bottom != null) {
                    return bottom;
                }
            }
        }

        return null;
    }

    static boolean deep(java.util.function.BooleanSupplier empty, Runnable descend) {
        int depth = 0;
        while (depth < 64 && empty.getAsBoolean()) {
            depth++;
            descend.run();
        }
        return depth >= 12;
    }

    static <P> P lava(Floor<P> floor, java.util.function.Predicate<P> visible) {
        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                P bottom = floor.at(dx, dz);
                if (bottom != null && visible.test(bottom)) return bottom;
            }
        }
        return null;
    }

    static boolean chamber(double headroom, Air air) {
        if (headroom < 10.0) return false;
        int all = 0, empty = 0;
        int r = 12;
        for (int dx = -r; dx <= r; dx += 2) {
            for (int dy = -r; dy <= r; dy += 2) {
                for (int dz = -r; dz <= r; dz += 2) {
                    if (dx * dx + dy * dy + dz * dz > r * r) continue;
                    all++;
                    if (air.at(dx, dy, dz)) empty++;
                }
            }
        }
        return empty >= all * 0.45;
    }
}
