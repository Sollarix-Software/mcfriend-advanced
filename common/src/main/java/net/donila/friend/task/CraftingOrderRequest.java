package net.donila.friend.task;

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
        if (player.isSpectator() || !player.isAlive()) return;
        // A former owner can recover only their own archived stacks, even after losing control.
        if (action == Action.COLLECT) {
            var pending = player.serverLevel().getEntitiesOfClass(BoryaEntity.class,
                player.getBoundingBox().inflate(8), b -> b.isAlive() && player.distanceToSqr(b) <= 64
                    && b.tasks().craftingOrder().hasRefund(player.getUUID())).stream()
                .min(java.util.Comparator.comparingDouble(player::distanceToSqr));
            if (pending.isPresent()) {
                var refund = pending.get().tasks().craftingOrder();
                refund.claimRefund(player.getUUID(), player.getInventory());
                player.sendSystemMessage(Component.translatable(refund.hasRefund(player.getUUID())
                    ? "mcfriend.order.refund" : "mcfriend.order.collected"));
                return;
            }
        }
        BoryaEntity who = Wheel.nearest2(player);
        if (who == null || player.distanceToSqr(who) > 64) {
            player.sendSystemMessage(Component.translatable("mcfriend.order.nearby"));
            return;
        }
        CraftingOrder order = who.tasks().craftingOrder();
        if (order.hasRefund(player.getUUID())) {
            player.sendSystemMessage(Component.translatable("mcfriend.order.refund"));
            return;
        }
        if (action != Action.START && order.occupied() && !order.belongsTo(player.getUUID())) {
            player.sendSystemMessage(Component.translatable("mcfriend.order.busy"));
            return;
        }
        switch (action) {
            case START -> {
                ResourceLocation id = ResourceLocation.tryParse(item);
                var target = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
                var home = who.home().home();
                if (who.perished() || order.belongsTo(player.getUUID())
                    || (home != null && home.whose() != null && !home.whose().equals(player.getUUID()))) {
                    player.sendSystemMessage(Component.translatable("mcfriend.order.busy"));
                    return;
                }
                if (!order.startForHome(player.getUUID(), home == null ? null : home.whose(), target, quantity)) {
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
