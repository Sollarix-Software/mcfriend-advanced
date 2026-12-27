package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.Platform;
import net.donila.friend.wheel.Wheel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.donila.friend.platform.Network;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;

public record CraftingOrderRequest(Action action, String item, int quantity) implements Network.Payload {
    public enum Action { START, STATUS, CANCEL, COLLECT }

    public static final ResourceLocation ID = McFriend.id("crafting_order");

    public static void register() {
        var network = Platform.get().network();
        network.c2s(new Network.Type<>(CraftingOrderRequest.class, ID, CraftingOrderRequest::read));
        network.onServer(CraftingOrderRequest.class, (request, context) ->
                context.server().execute(() -> request.handle(context.player())));
    }

    @Override public ResourceLocation id() { return ID; }

    @Override public void write(FriendlyByteBuf buf) {
        buf.writeEnum(action);
        buf.writeUtf(item, 128);
        buf.writeVarInt(quantity);
    }

    private static CraftingOrderRequest read(FriendlyByteBuf buf) {
        return new CraftingOrderRequest(buf.readEnum(Action.class), buf.readUtf(128), buf.readVarInt());
    }

    private void handle(ServerPlayer player) {
        BoryaEntity who = Wheel.nearest2(player);
        if (who == null || player.isSpectator() || !player.isAlive() || player.distanceToSqr(who) > 64) {
            player.sendSystemMessage(Component.translatable("mcfriend.order.nearby"));
            return;
        }
        CraftingOrder order = who.tasks().craftingOrder();
        if (order.occupied() && !order.belongsTo(player.getUUID())) {
            player.sendSystemMessage(Component.translatable("mcfriend.order.busy"));
            return;
        }
        switch (action) {
            case START -> {
                ResourceLocation id = ResourceLocation.tryParse(item);
                var target = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
                var home = who.home().home();
                if (order.occupied() || who.perished()
                    || (home != null && home.whose() != null && !home.whose().equals(player.getUUID()))) {
                    player.sendSystemMessage(Component.translatable("mcfriend.order.busy"));
                    return;
                }
                if (!order.start(player.getUUID(), target, quantity)) {
                    player.sendSystemMessage(Component.translatable("mcfriend.order.invalid"));
                    return;
                }
            }
            case CANCEL -> order.cancel(player.getUUID());
            case COLLECT -> {
                boolean hadOrder = order.occupied();
                order.collect(player);
                if (hadOrder && !order.occupied()) {
                    player.sendSystemMessage(Component.translatable("mcfriend.order.collected"));
                    return;
                }
            }
            case STATUS -> { }
        }
        player.sendSystemMessage(order.status());
    }
}
