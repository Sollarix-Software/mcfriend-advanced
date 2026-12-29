package net.donila.friend.perception;

import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.gameevent.GameEvent;

public final class HearingProbe {
    private HearingProbe() {}

    public static void verify() {
        if (!"?".equals(Hearing.eventName(null)) || !"minecraft:explode".equals(Ears.word(GameEvent.EXPLODE))) {
            throw new AssertionError("event name fallback");
        }
        Vec3 outer = new Vec3(1, 2, 3);
        Vec3 inner = new Vec3(4, 5, 6);
        int[] calls = {0};
        Ears.emitFirework(event -> event == GameEvent.EXPLODE, outer, () -> {
            calls[0]++;
            Ears.emitFirework(event -> event == GameEvent.EAT, inner, () -> {
                calls[0]++;
                expect(outer);
            });
            try {
                Ears.emitFirework(event -> event == GameEvent.EXPLODE, inner, () -> {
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
