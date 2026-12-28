package net.donila.friend.entity;

/** Check movement at boundary values without spawning a Minecraft entity. */
public final class WalkerMotionAcceptance {
    private WalkerMotionAcceptance() {}

    private static void require(boolean good, String message) {
        if (!good) throw new AssertionError(message);
    }

    public static void verify() {
        require(WalkerActions.horizontal(0, 0, 1) == 0, "avoid division by zero on a vertical jump");
        require(WalkerActions.horizontal(-3, 5, 0.5) == -0.3, "launch along the route");
        require(WalkerActions.tuck(0.9f, 1f) == 1f && WalkerActions.tuck(0.1f, 0f) == 0f,
            "clamp the tail animation at both endpoints");
        require(WalkerActions.fallTicks(0.04, 0, true) == 1 && WalkerActions.fallTicks(0.04, 0, false) == 2,
            "retain the legacy order of gravity and position updates");
        require(WalkerActions.fallTicks(10000, 0, false) == 60, "cap descent prediction");
        require(WalkerFooting.preferExit(true, false, 9.0, 0.5)
            && !WalkerFooting.preferExit(false, true, 0.5, 9.0)
            && WalkerFooting.preferExit(true, true, 0.5, 9.0)
            && !WalkerFooting.preferExit(true, true, 1, 1), "prefer clear exits and keep the first equal candidate");
    }
}
