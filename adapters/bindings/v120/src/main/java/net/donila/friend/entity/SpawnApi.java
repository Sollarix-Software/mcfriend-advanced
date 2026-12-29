package net.donila.friend.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;

final class SpawnApi {
    private SpawnApi() {}

    static final ArrivalPolicy POLICY = ArrivalPolicy.CREATION_MARKER;

    static void finish(ServerLevel world, Mob mob, DifficultyInstance difficulty, MobSpawnType reason) {
        mob.finalizeSpawn(world, difficulty, reason, null, null);
    }
}
