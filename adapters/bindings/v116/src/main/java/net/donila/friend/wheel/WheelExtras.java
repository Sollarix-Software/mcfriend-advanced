package net.donila.friend.wheel;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.network.ServerPlayerEntity;

/** Optional integrations and menu differences for this game version. */
final class WheelExtras {
    private WheelExtras() {}

    static final boolean LEGACY_MENU = true;

    static String action(WheelPick choice) { return choice.id(); }

    static String recoveryBlock(ServerPlayerEntity player) {
        return "";
    }

    static boolean creative(ServerPlayerEntity player) { return player.isCreative(); }

    static WheelShow.Answer cooking(ServerPlayerEntity player, BoryaEntity borya) {
        return null;
    }

    static WheelShow.Answer loot(ServerPlayerEntity player, BoryaEntity borya) {
        return null;
    }

    static java.util.UUID extraRequester(BoryaEntity who) { return null; }

    static void cancelExtra(BoryaEntity who, java.util.UUID player) {}

    static boolean chooseKitchen(ServerPlayerEntity player, BoryaEntity borya, String id) {
        return false;
    }

    static boolean chooseLoot(ServerPlayerEntity player, BoryaEntity borya, String id) {
        return false;
    }

}
