package net.donila.friend.entity;

import net.donila.friend.platform.Platform;
import net.donila.friend.platform.Network;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;

final class ArrivalHooks {
    private ArrivalHooks() {}

    static void register() {
        Platform.get().network().c2s(new Network.Type<>(WorldLoaded.class, WorldLoaded.ID, WorldLoaded::read));
        Platform.get().network().onServer(WorldLoaded.class, (sign, context) -> context.server().execute(() -> Appearance.loaded2(context.player())));
    }

    static boolean existing(ServerLevel level) {
        return CompanionWorld.choice(level.getServer()) == CompanionMode.Choice.EXISTING;
    }

    static ServerLevel destination(ServerPlayer player, ServerLevel overworld) {
        return player.serverLevel();
    }

    static void spawn(BoryaEntity borya, ServerLevel world3) {
        borya.finalizeSpawn(world3, world3.getCurrentDifficultyAt(borya.blockPosition()), MobSpawnType.COMMAND, null, null);
    }
}
