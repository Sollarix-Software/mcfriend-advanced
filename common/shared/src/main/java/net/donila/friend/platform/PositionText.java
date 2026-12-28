package net.donila.friend.platform;

import net.minecraft.core.Vec3i;

public final class PositionText {
    private PositionText() {}

    public static String format(Vec3i pos) {
        return pos.toShortString();
    }
}
