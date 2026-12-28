package net.donila.friend.task;

import java.util.function.BooleanSupplier;
import net.donila.friend.skills.OpenSkills;

/** Evaluate the free space around the body, including head clearance. */
final class CaveRoom {
    private CaveRoom() {}

    interface Space {
        boolean open(int x, int y, int z);
    }

    static boolean narrow(Space space) {
        int passages = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && space.open(dx, 0, dz) && space.open(dx, 1, dz)
                        && ++passages > 3) return false;
            }
        }
        for (int height = 2; height <= 4; height++) {
            if (!space.open(0, height, 0)) return true;
        }
        return false;
    }

    static boolean underground(BooleanSupplier belowSurface) {
        return OpenSkills.mine() && belowSurface.getAsBoolean();
    }

    static boolean underPoint(java.util.function.IntFunction<Boolean> overhead) {
        for (int height = 2; height <= 12; height++) {
            Boolean pointsDown = overhead.apply(height);
            if (pointsDown != null) return pointsDown;
        }
        return false;
    }
}
