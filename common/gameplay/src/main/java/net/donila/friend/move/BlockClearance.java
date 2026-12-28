package net.donila.friend.move;

import java.util.List;

/** Clearance in blocks, including diagonals, from a planned construction. */
abstract class BlockClearance<P> {
    private final List<P> blocks;

    BlockClearance(List<P> blocks) {
        this.blocks = blocks;
    }

    abstract int x(P block);
    abstract int y(P block);
    abstract int z(P block);

    public final int body(P feet) {
        int nearest = Integer.MAX_VALUE;
        for (P block : blocks) {
            int dx = Math.abs(x(block) - x(feet));
            int dy = Math.abs(y(block) - y(feet));
            int dz = Math.abs(z(block) - z(feet));
            nearest = Math.min(nearest, Math.max(Math.max(dx, dz), dy));
        }
        return nearest;
    }

    public final double toll(P feet, double walkCost) {
        return 0.0;
    }
}
