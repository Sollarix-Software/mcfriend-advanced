package net.donila.friend.wheel;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerPlayer;

/** Optional integrations and menu differences for this game version. */
abstract class WheelIntegrations {
    static final boolean LEGACY_MENU = true;

    static WheelShow.Answer cooking(ServerPlayer player, BoryaEntity borya) {
        return null;
    }

    static WheelShow.Answer loot(ServerPlayer player, BoryaEntity borya) {
        return null;
    }

    static boolean chooseKitchen(ServerPlayer player, BoryaEntity borya, String id) {
        return false;
    }

    static boolean chooseLoot(ServerPlayer player, BoryaEntity borya, String id) {
        return false;
    }

}
