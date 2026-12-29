package net.donila.friend.entity;

import net.donila.friend.entity.CompanionMode.Choice;

public final class ArrivalProbe {
    private ArrivalProbe() {}

    public static void verify() {
        // The serialized level carries the creation marker even before the first tick.
        if (!ArrivalHooks.PREFER_LOCAL_SPAWN || !ArrivalHooks.USE_CREATION_MARKER) {
            throw new AssertionError("changed first-appearance or AI defaults");
        }
        for (String current : new String[]{"overworld", "nether", "end", "custom"}) {
            boolean supported = current.equals("overworld") || current.equals("custom");
            String actual = FirstAppearance.destination(current, "overworld", ArrivalHooks.PREFER_LOCAL_SPAWN,
                    world -> world.equals("overworld") || world.equals("custom"));
            if (!actual.equals(supported ? current : "overworld")) throw new AssertionError("spawn in " + current);
            if (!FirstAppearance.destination(current, "overworld", false, world -> true).equals("overworld")) {
                throw new AssertionError("overworld-only arrival");
            }
        }
        var registry = new CompanionRegistry();
        var owner = java.util.UUID.randomUUID();
        var saved = java.util.UUID.randomUUID();
        registry.restore(null, java.util.Map.of(owner, saved), null, null);
        if (registry.maySpawn(owner, () -> false) || !saved.equals(registry.entity(owner))) {
            throw new AssertionError("unloaded personal companion must retain its UUID");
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
