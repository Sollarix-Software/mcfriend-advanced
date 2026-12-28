package net.donila.friend.move;

import java.util.function.IntBinaryOperator;

/** Prefer nearby sky over a dry shaft. Map estimates never access live chunks. */
abstract class SurfaceSearch<W> {
    public static final int NEAR = 48;
    static final int SKY_NEARBY = 6;
    private static final int[] HEIGHTS = {0, 1, -1};

    abstract boolean loaded(W level, int x, int z);
    abstract int height(W level, int x, int z);
    abstract boolean dry(W level, int x, int y, int z);
    abstract boolean besideSource(W level, int x, int y, int z);
    abstract boolean standingOutside(W level, int x, int y, int z);
    abstract Surface.Exit exit(int x, int y, int z, String how);

    final Surface.Exit nearby(W level, int ox, int oy, int oz) {
        for (int d = 1; d <= SKY_NEARBY; d++) {
            for (int dx = -d; dx <= d; dx++) {
                for (int dz = -d; dz <= d; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != d) continue;
                    int x = ox + dx, z = oz + dz;
                    if (!loaded(level, x, z)) continue;
                    for (int dy : HEIGHTS) {
                        if (standingOutside(level, x, oy + dy, z)) return exit(x, oy + dy, z, "небо рядом в " + d + " бл");
                    }
                }
            }
        }
        for (int d = 0; d <= NEAR; d++) {
            for (int dx = -d; dx <= d; dx++) {
                for (int dz = -d; dz <= d; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != d) continue;
                    int x = ox + dx, z = oz + dz;
                    if (d != 0 && !loaded(level, x, z)) continue;
                    int top = height(level, x, z);
                    if (open(level, x, z, oy, top)) {
                        return exit(x, top, z, d == 0 ? "свой столб" : "сухой столб в " + d + " бл");
                    }
                }
            }
        }
        return null;
    }

    private boolean open(W level, int x, int z, int feetY, int top) {
        if (!dry(level, x, top - 1, z)) return false;
        for (int y = feetY + 1; y < top; y++) {
            if (!dry(level, x, y, z) || besideSource(level, x, y, z)) return false;
        }
        return true;
    }

    final Surface.Exit estimate(int ox, int oz, int sea, IntBinaryOperator floor) {
        for (int d = 64; d <= 512; d += 16) {
            Surface.Exit best = null;
            int bestGap = Integer.MAX_VALUE;
            for (int dx = -d; dx <= d; dx += 16) {
                for (int dz = -d; dz <= d; dz += 16) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != d) continue;
                    int gap = dx * dx + dz * dz;
                    if (gap >= bestGap) continue;
                    int x = ox + dx, z = oz + dz;
                    int ground = floor.applyAsInt(x, z);
                    if (ground <= sea) continue;
                    bestGap = gap;
                    best = exit(x, ground, z, "суша по карте мира в " + d + " бл");
                }
            }
            if (best != null) return best;
        }
        return null;
    }
}
