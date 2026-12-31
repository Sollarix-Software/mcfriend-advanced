package net.donila.friend.wheel;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerPlayer;

/** Optional integrations and menu differences for this game version. */
final class WheelExtras {
    private WheelExtras() {}

    static WheelShow.Answer cooking(ServerPlayer player, BoryaEntity who) {
        var order = who.tasks().kitchen;
        return order == null ? null : order.action(player, who);
    }

    static WheelShow.Answer loot(ServerPlayer player, BoryaEntity who) {
        var order = who.tasks().lootr;
        return order == null ? null : order.action(player, who);
    }

    static java.util.UUID extraRequester(BoryaEntity who) {
        var orders = who.tasks();
        if (orders.kitchen != null && orders.kitchen.requester() != null) return orders.kitchen.requester();
        return orders.lootr == null ? null : orders.lootr.requester();
    }

    static void cancelExtra(BoryaEntity who, java.util.UUID player) {
        var orders = who.tasks();
        if (orders.kitchen != null && player.equals(orders.kitchen.requester())) orders.kitchen.end(who);
        if (orders.lootr != null && player.equals(orders.lootr.requester())) orders.lootr.end(who);
    }

    static boolean chooseKitchen(ServerPlayer player, BoryaEntity who, String id) {
        var order = who.tasks().kitchen;
        return order != null && order.choose(player, who, id);
    }

    static boolean chooseLoot(ServerPlayer player, BoryaEntity who, String id) {
        var order = who.tasks().lootr;
        return order != null && order.choose(player, who, id);
    }

    static String action(WheelPick choice) { return choice.choice(); }

    static String recoveryBlock(ServerPlayer player) {
        return net.donila.friend.module.recovery.RecoveryModule.revivalBlock(player);
    }

    static boolean creative(ServerPlayer player) { return player.getAbilities().instabuild; }
}
