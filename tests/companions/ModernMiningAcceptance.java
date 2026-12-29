package net.donila.friend.move;

public final class ModernMiningAcceptance {
    private ModernMiningAcceptance() {}

    public static void verify() {
        speed(-1, 1.0, 1.0);   // Neither Haste nor Conduit Power.
        speed(-1, 1.5, 1.5);   // Attribute without effects.
        speed(0, 1.0, 1.2);    // Haste I on 1.20.1 (no attribute).
        speed(1, 1.5, 2.1);    // Vanilla reports the highest amplifier, even with both effects.
        speed(2, 0.0, 0.0);    // An attribute that disables breaking must be respected.
    }

    private static void speed(int amplifier, double attribute, double expected) {
        double actual = Breaking.haste(amplifier, attribute);
        if (!(Math.abs(actual - expected) < 1E-9)) {
            throw new AssertionError("Mining multiplier " + actual + " instead of " + expected);
        }
    }
}
