package net.donila.friend.client;

import java.util.function.BooleanSupplier;
import net.donila.friend.platform.ClientOnly;

@ClientOnly
abstract class PlacementPreview {
    static boolean wait2;
    static boolean furnace;

    public static void show(boolean enabled, boolean smelter) {
        wait2 = enabled;
        furnace = smelter;
    }

    public static void forget() { wait2 = false; }

    static boolean allowed(boolean replaceable, boolean dry, BooleanSupplier supported, BooleanSupplier clear) {
        return replaceable && dry && supported.getAsBoolean() && clear.getAsBoolean();
    }

    static int tint(boolean allowed, int alpha, int red, int green, int blue) {
        if (!allowed) {
            green = green * 2 / 5;
            blue = blue * 2 / 5;
        }
        return (alpha * 120 / 255) << 24 | red << 16 | green << 8 | blue;
    }
}
