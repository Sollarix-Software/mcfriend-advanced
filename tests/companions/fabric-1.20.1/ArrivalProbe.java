package net.donila.friend.entity;

import net.donila.friend.entity.CompanionMode.Choice;

public final class ArrivalProbe {
    private ArrivalProbe() {}

    public static void verify() {
        // The serialized level carries the creation marker even before the first tick.
        if (!ArrivalHooks.POLICY.preferLocalSpawn || !ArrivalHooks.POLICY.useCreationMarker) {
            throw new AssertionError("changed first-appearance or AI defaults");
        }
        for (String current : new String[]{"overworld", "nether", "end", "custom"}) {
            boolean supported = current.equals("overworld") || current.equals("custom");
            String actual = FirstAppearance.destination(current, "overworld", ArrivalHooks.POLICY.preferLocalSpawn,
                    world -> world.equals("overworld") || world.equals("custom"));
            if (!actual.equals(supported ? current : "overworld")) throw new AssertionError("spawn in " + current);
            if (!FirstAppearance.destination(current, "overworld", false, world -> true).equals("overworld")) {
                throw new AssertionError("overworld-only arrival");
            }
        }
        if (FirstAppearance.resolve(true, () -> false)
                || !FirstAppearance.resolve(true, () -> true)
                || !FirstAppearance.resolve(false, () -> { throw new AssertionError("spawn in old world"); })) {
            throw new AssertionError("a rejected insertion must remain retryable");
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
                boolean inherit = AiStorage.inheritConfig(ArrivalHooks.POLICY.useCreationMarker, choice, ticks, () -> {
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
