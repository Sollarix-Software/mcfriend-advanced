package net.donila.friend.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;

public final class ArrivalHooks {
    private ArrivalHooks() {}

    // Defaults for saves predating per-world AI and for the original spawn location.
    static final boolean USE_CREATION_MARKER = true;
    static final boolean PREFER_LOCAL_SPAWN = true;

    public static void spawn(ServerLevel world3, Mob mob) {
        mob.finalizeSpawn(world3, world3.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null, null);
    }
}
