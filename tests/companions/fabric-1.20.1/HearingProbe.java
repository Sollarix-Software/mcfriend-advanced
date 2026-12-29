package net.donila.friend.perception;

import net.minecraft.world.phys.Vec3;

public final class HearingProbe {
    private HearingProbe() {}

    public static void verify() {
        Vec3 outer = new Vec3(1, 2, 3);
        Vec3 inner = new Vec3(4, 5, 6);
        int[] calls = {0};
        Ears.emitFirework(true, outer, () -> {
            calls[0]++;
            Ears.emitFirework(false, inner, () -> {
                calls[0]++;
                expect(outer);
            });
            try {
                Ears.emitFirework(true, inner, () -> {
                    calls[0]++;
                    expect(inner);
                    throw new IllegalStateException("test");
                });
                throw new AssertionError("event callback failure swallowed");
            } catch (IllegalStateException expected) {
                expect(outer);
            }
        });
        expect(null);
        if (calls[0] != 3) throw new AssertionError("duplicated or missed event");
    }

    private static void expect(Vec3 position) {
        if (Hearing.FIREWORK_ORIGIN.get() != position) throw new AssertionError("incorrect firework source");
    }
}
