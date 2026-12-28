package net.donila.friend.wheel;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerPlayer;

/** Optional integrations and menu differences for this game version. */
final class WheelExtras {
    private WheelExtras() {}

    static final boolean LEGACY_MENU = false;

    static String action(WheelPick choice) { return choice.choice(); }

    static String recoveryBlock(ServerPlayer player) {
        return net.donila.friend.module.recovery.RecoveryModule.revivalBlock(player);
    }

    static boolean creative(ServerPlayer player) { return player.getAbilities().instabuild; }

    static WheelShow.Answer cooking(ServerPlayer player, BoryaEntity borya) {
        return borya.tasks().kitchen.action(player, borya);
    }

    static WheelShow.Answer loot(ServerPlayer player, BoryaEntity borya) {
        return borya.tasks().lootr.action(player, borya);
    }

    static boolean chooseKitchen(ServerPlayer player, BoryaEntity borya, String id) {
        return borya.tasks().kitchen.choose(player, borya, id);
    }

    static boolean chooseLoot(ServerPlayer player, BoryaEntity borya, String id) {
        return borya.tasks().lootr.choose(player, borya, id);
    }

}
