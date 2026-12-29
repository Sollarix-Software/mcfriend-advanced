package net.donila.friend.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;

/** First arrivals and debug spawns use the difficulty at the actual landing position. */
public final class ArrivalHooks {
    private ArrivalHooks() {}

    static final ArrivalPolicy POLICY = SpawnApi.POLICY;

    public static void spawn(ServerLevel world, Mob mob) {
        SpawnApi.finish(world, mob, world.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND);
    }
}
