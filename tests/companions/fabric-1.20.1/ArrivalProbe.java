package net.donila.friend.entity;

import net.donila.friend.entity.CompanionMode.Choice;

public final class ArrivalProbe {
    private ArrivalProbe() {}

    public static void verify() {
        // The serialized level carries the creation marker even before the first tick.
        if (!ArrivalHooks.SPAWN_IN_PLAYER_DIMENSION || !ArrivalHooks.USE_CREATION_MARKER) {
            throw new AssertionError("changed first-appearance or AI defaults");
        }
        for (Choice choice : Choice.values()) {
            for (long ticks : new long[]{0L, 24000L}) {
                boolean inherit = AiStorage.inheritConfig(ArrivalHooks.USE_CREATION_MARKER, choice, ticks, () -> {
                    throw new AssertionError("the appearance record must stay unopened");
                });
                if (inherit != (choice == Choice.EXISTING)) throw new AssertionError("old world: " + choice);
            }
        }
        if (AiStorage.inheritConfig(true, null, 0, () -> true)
                || AiStorage.inheritConfig(false, Choice.EXISTING, 0, () -> false)
                || !AiStorage.inheritConfig(false, null, 0, () -> true)
                || !AiStorage.inheritConfig(false, null, 1, () -> false)) {
            throw new AssertionError("first-appearance migration fallback");
        }
    }
}
