package net.donila.friend.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;

final class ArrivalHooks {
    private ArrivalHooks() {}

    // Defaults for saves predating per-world AI and for the original spawn location.
    static final boolean USE_CREATION_MARKER = true;
    static final boolean SPAWN_IN_PLAYER_DIMENSION = true;

    static void spawn(BoryaEntity borya, ServerLevel world3) {
        borya.finalizeSpawn(world3, world3.getCurrentDifficultyAt(borya.blockPosition()), MobSpawnType.COMMAND, null, null);
    }
}
