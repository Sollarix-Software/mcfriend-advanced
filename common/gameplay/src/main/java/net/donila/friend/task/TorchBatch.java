package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

/** A batch is staged on accessible bag slots. Nothing is committed until every output fits. */
abstract class TorchBatch {
    enum Part { FUEL, LOG, PLANK, STICK, TORCH }

    abstract int find(Part part, int amount);
    abstract boolean craft(Part result, int first, int second);
    abstract void commit();

    final boolean batch(boolean apply) {
        int fuel = find(Part.FUEL, 1);
        if (fuel < 0) return false;
        int stick = find(Part.STICK, 1);
        if (stick < 0) {
            int planks = find(Part.PLANK, 2);
            if (planks < 0) {
                int log = find(Part.LOG, 1);
                if (log < 0 || !craft(Part.PLANK, log, -1)) return false;
                planks = find(Part.PLANK, 2);
            }
            if (planks < 0 || !craft(Part.STICK, planks, planks)) return false;
            stick = find(Part.STICK, 1);
        }
        if (stick < 0 || !craft(Part.TORCH, fuel, stick)) return false;
        if (apply) commit();
        return true;
    }

    static void fill(BoryaEntity who, int target) {
        while (OwnMine.carriedTorchCount(who) < target) {
            if (!new MineTorches(who).batch(true)) break;
        }
    }

    static boolean prepare(BoryaEntity who) {
        if (OwnMine.carriedTorchCount(who) < 8) fill(who, 16);
        return OwnMine.carriedTorchCount(who) >= 4;
    }
}
