package net.donila.friend.wheel;

import net.minecraft.server.level.ServerPlayer;

/** Optional integrations and menu differences for this game version. */
final class WheelExtras extends WheelIntegrations {
    private WheelExtras() {}

    static String action(WheelPick choice) { return choice.choice(); }

    static String recoveryBlock(ServerPlayer player) {
        return net.donila.friend.module.recovery.RecoveryModule.revivalBlock(player);
    }

    static boolean creative(ServerPlayer player) { return player.getAbilities().instabuild; }
}
