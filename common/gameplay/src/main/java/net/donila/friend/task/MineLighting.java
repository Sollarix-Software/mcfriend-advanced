package net.donila.friend.task;

import java.util.function.BooleanSupplier;

/** Torch placement throttles successful changes only. */
final class MineLighting {
    private int last = -100;

    boolean ready(int tick) { return tick - last >= 20; }

    boolean place(int tick, BooleanSupplier placement) {
        if (!ready(tick) || !placement.getAsBoolean()) return false;
        last = tick;
        return true;
    }

    static boolean planned(int dx, int dy, int dz, int along) {
        if (dy < 0 || dy > 1) return false;
        int corridor = Math.abs((along & 1) == 0 ? dz : dx);
        int branch = Math.abs((along & 1) == 0 ? dx : dz);
        return corridor >= 1 && corridor <= 64 && (branch == 0 || corridor % 4 == 0 && branch <= 16);
    }
}
