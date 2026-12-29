package net.donila.friend.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;

public final class ArrivalHooks {
    private ArrivalHooks() {}

    static final ArrivalPolicy POLICY = ArrivalPolicy.CREATION_MARKER;

    public static void spawn(ServerLevel world3, Mob mob) {
        mob.finalizeSpawn(world3, world3.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null, null);
    }
}
