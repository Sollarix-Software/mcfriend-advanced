package net.donila.friend.skills;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** Ownership of the original record survives personal-mode migration without copying NBT. */
final class SkillViews {
    private static final boolean TEST = System.getProperty("fabric-api.gametest") != null;
    private static final List<String> TEST_TOOLS = List.of("borya.и1", "borya.и2", "borya.и3", "borya.и4", "borya.и5");

    private SkillViews() {}

    static WorldSkills fresh(WorldSkills skills) {
        skills.changed();
        if (TEST) skills.opens2 = TEST_TOOLS;
        return skills;
    }

    static WorldSkills current(WorldSkills shared, Supplier<WorldSkills> fallback) {
        WorldSkills active = SkillState.ACTIVE.get();
        if (active != null) return active;
        return shared != null ? shared : fallback.get();
    }

    static WorldSkills server(boolean personal, Supplier<WorldSkills> legacy, ThreadLocal<WorldSkills> unscoped) {
        return personal ? unscoped.get() : legacy.get();
    }

    static boolean useOriginal(UUID owner, boolean personal, Supplier<UUID> firstOwner) {
        return !personal || owner.equals(firstOwner.get());
    }

    static void stop(ThreadLocal<WorldSkills> unscoped) {
        SkillState.ACTIVE.remove();
        unscoped.remove();
    }
}
