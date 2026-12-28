package net.donila.friend.platform;

import net.minecraft.util.math.Vec3i;

public final class PositionText {
    private PositionText() {}

    public static String format(Vec3i pos) {
        // The 1.16.5 dedicated server does not include Vec3i.toShortString.
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }
}
