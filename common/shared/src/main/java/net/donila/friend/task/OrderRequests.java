package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wheel.Wheel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

final class OrderRequests {
    private OrderRequests() {}

    static void handle(ServerPlayer player, CraftingOrderRequest request) {
        REQUESTS.handle(player, player.getUUID(), player.isSpectator(), player.isAlive(),
            request.action(), request.item(), request.quantity());
    }

    private static final OrderConversation<ServerPlayer> REQUESTS = new OrderConversation<ServerPlayer>() {
        BoryaEntity selection(ServerPlayer player) { return Wheel.takeSelection(player); }
        double distance(ServerPlayer player, BoryaEntity who) {
            return who.level() == player.level() ? player.distanceToSqr(who) : Double.POSITIVE_INFINITY;
        }
        boolean refuses(BoryaEntity who, ServerPlayer player) { return who.refusesHelp(player); }
        void refund(CraftingOrder order, UUID owner, ServerPlayer player) { order.claimRefund(owner, player.getInventory()); }
        void collect(CraftingOrder order, ServerPlayer player) { order.collect(player); }
        boolean start(CraftingOrder order, UUID owner, UUID resident, String item, int count) {
            ResourceLocation id = ResourceLocation.tryParse(item);
            return order.startForHome(owner, resident, id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id), count);
        }
        void respond(ServerPlayer player, String key) { player.sendSystemMessage(Component.translatable(key)); }
        void status(ServerPlayer player, CraftingOrder order) { player.sendSystemMessage(order.status()); }
    };

}
