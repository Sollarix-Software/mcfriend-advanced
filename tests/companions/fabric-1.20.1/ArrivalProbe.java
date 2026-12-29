package net.donila.friend.entity;

import net.donila.friend.entity.CompanionMode.Choice;

public final class ArrivalProbe {
    private ArrivalProbe() {}

    private static void interpolation() {
        try {
            // 1.20.1 sends both relative movement and teleports through the seven-argument method.
            var hook = CompanionBindings.class.getDeclaredMethod("lerpTo", double.class, double.class,
                double.class, float.class, float.class, int.class, boolean.class);
            if (BoryaEntity.class.getMethod(hook.getName(), hook.getParameterTypes()).getDeclaringClass()
                    != CompanionBindings.class) throw new AssertionError("packet bypasses the interpolation hook");
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("wrong interpolation descriptor", e);
        }
        if (CompanionBody.snap(true, () -> 16.0 * 16.0) || !CompanionBody.snap(true, () -> 257.0)
                || CompanionBody.snap(false, () -> { throw new AssertionError("server interpolation"); })) {
            throw new AssertionError("snap only distant client-side moves");
        }
        if (CompanionBody.ridingOffset(true, () -> { throw new AssertionError("boat fallback"); }) != -0.35
                || CompanionBody.ridingOffset(false, () -> 0.125) != 0.125) {
            throw new AssertionError("riding offset");
        }
    }

    private static void wireOrder() {
        var accessors = java.util.List.of(CompanionBindings.OWNER, CompanionBindings.FACE,
            CompanionBindings.SAYS, CompanionBindings.VEIN, CompanionBindings.VEIN_HOLD,
            CompanionBindings.LIE, CompanionBindings.SHOWS, CompanionBindings.LOOKS,
            CompanionBindings.TIGHT, CompanionBindings.FALLEN_STATE, CompanionBindings.HUNT,
            CompanionBindings.HAND_LIGHT, CompanionBindings.SCARF, CompanionBindings.COAT,
            CompanionBindings.BASE_SKIN);
        var defaults = new java.util.HashMap<Integer, Object>();
        CompanionDefaults.apply(new CompanionDefaults.Sink() {
            public <T> void define(net.minecraft.network.syncher.EntityDataAccessor<T> key, T value) {
                if (defaults.put(key.getId(), value) != null) throw new AssertionError("duplicate field");
            }
        }, CompanionBindings.FALLEN_STATE);
        for (int i = 0; i < accessors.size(); i++) {
            int id = accessors.get(i).getId();
            if (id != CompanionBindings.OWNER.getId() + i || !defaults.containsKey(id)) {
                throw new AssertionError("changed data index or missing default " + i);
            }
        }
        if (!Boolean.FALSE.equals(defaults.get(CompanionBindings.FALLEN_STATE.getId()))
                || !java.util.Optional.empty().equals(defaults.get(CompanionBindings.OWNER.getId()))) {
            throw new AssertionError("owner or death default");
        }
    }

    public static void verify() {
        interpolation();
        wireOrder();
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
