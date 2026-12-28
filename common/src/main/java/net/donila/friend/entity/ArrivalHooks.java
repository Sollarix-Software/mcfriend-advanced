package net.donila.friend.entity;

import net.donila.friend.platform.Platform;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;

final class ArrivalHooks {
    private ArrivalHooks() {}

    static void register() {
        Platform.get().network().c2s(WorldLoaded.TYPE, WorldLoaded.CODEC);
        Platform.get().network().onServer(WorldLoaded.TYPE, (sign, context) -> context.server().execute(() -> Appearance.loaded2(context.player())));
    }

    static boolean existing(ServerLevel level) {
        return Appearance.legacySave(level.getServer()) || level.getGameTime() > 0;
    }

    static ServerLevel destination(ServerPlayer player, ServerLevel overworld) {
        return overworld;
    }

    static void spawn(BoryaEntity borya, ServerLevel world3) {
        borya.finalizeSpawn(world3, world3.getCurrentDifficultyAt(borya.blockPosition()), MobSpawnType.COMMAND, null);
    }
}
