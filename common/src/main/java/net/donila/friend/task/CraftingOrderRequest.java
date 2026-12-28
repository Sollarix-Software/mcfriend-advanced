package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.Platform;
import net.donila.friend.wheel.Wheel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

public record CraftingOrderRequest(Action action, String item, int quantity) implements CustomPacketPayload {
    public enum Action { START, STATUS, CANCEL, COLLECT }

    public static final Type<CraftingOrderRequest> TYPE = new Type<>(McFriend.id("crafting_order"));

    public static Type<CraftingOrderRequest> channel() { return TYPE; }

    public static final StreamCodec<FriendlyByteBuf, CraftingOrderRequest> CODEC =
        CustomPacketPayload.codec(CraftingOrderRequest::write, CraftingOrderRequest::read);

    public static void register() {
        Platform.get().events().serverStopped(server -> OrderPlanner.clearIndex());
        var network = Platform.get().network();
        network.c2s(TYPE, CODEC);
        network.onServer(TYPE, (request, context) -> context.execute(() -> request.handle(context.player())));
    }

    @Override public Type<CraftingOrderRequest> type() { return TYPE; }

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(action);
        buf.writeUtf(item, 128);
        buf.writeVarInt(quantity);
    }

    private static CraftingOrderRequest read(FriendlyByteBuf buf) {
        return new CraftingOrderRequest(buf.readEnum(Action.class), buf.readUtf(128), buf.readVarInt());
    }

    private void handle(ServerPlayer player) {
        REQUESTS.handle(player, player.getUUID(), player.isSpectator(), player.isAlive(), action, item, quantity);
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
