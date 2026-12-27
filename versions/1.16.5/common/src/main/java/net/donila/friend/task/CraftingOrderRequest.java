package net.donila.friend.task;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.Platform;
import net.donila.friend.wheel.Wheel;
import net.minecraft.util.registry.Registry;
import net.minecraft.network.PacketByteBuf;
import net.donila.friend.net.PacketCodec;
import net.donila.friend.net.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.item.Items;

public record CraftingOrderRequest(Action action, String item, int quantity) implements CustomPayload {
    public enum Action { START, STATUS, CANCEL, COLLECT }

    public static final CustomPayload.Id<CraftingOrderRequest> TYPE = new CustomPayload.Id<>(McFriend.id("crafting_order"));
    public static final PacketCodec<PacketByteBuf, CraftingOrderRequest> CODEC =
        CustomPayload.codecOf(CraftingOrderRequest::write, CraftingOrderRequest::read);

    public static void register() {
        Platform.get().events().serverStopped(server -> OrderPlanner.clearIndex());
        Platform.get().network().c2s(TYPE, CODEC);
        Platform.get().network().onServer(TYPE, (request, context) ->
                context.server().execute(() -> request.handle(context.player())));
    }

    @Override public CustomPayload.Id<? extends CustomPayload> getId() { return TYPE; }

    private void write(PacketByteBuf buf) {
        buf.writeEnumConstant(action);
        buf.writeString(item, 128);
        buf.writeVarInt(quantity);
    }

    private static CraftingOrderRequest read(PacketByteBuf buf) {
        return new CraftingOrderRequest(buf.readEnumConstant(Action.class), buf.readString(128), buf.readVarInt());
    }

    private static void reply(ServerPlayerEntity player, net.minecraft.text.Text message) {
        player.sendMessage(message, false);
    }

    private void handle(ServerPlayerEntity player) {
        if (player.isSpectator() || !player.isAlive()) return;
        BoryaEntity who = Wheel.takeSelection(player);
        if (who == null || player.squaredDistanceTo(who) > 64 || who.getEntityWorld() != player.getEntityWorld()) {
            reply(player, new net.minecraft.text.TranslatableText("mcfriend.order.nearby"));
            return;
        }
        // Only the original requester can recover their supplies after a change of resident.
        CraftingOrder order = who.tasks().craftingOrder();
        if (order.hasRefund(player.getUuid())) {
            if (action == Action.COLLECT) order.claimRefund(player.getUuid(), player.inventory);
            reply(player, new net.minecraft.text.TranslatableText(order.hasRefund(player.getUuid())
                ? "mcfriend.order.refund" : "mcfriend.order.collected"));
            return;
        }
        if (action != Action.START && order.occupied() && !order.belongsTo(player.getUuid())) {
            reply(player, new net.minecraft.text.TranslatableText("mcfriend.order.busy"));
            return;
        }
        switch (action) {
            case START -> {
                Identifier id = Identifier.tryParse(item);
                net.minecraft.item.Item target = id == null ? Items.AIR : Registry.ITEM.get(id);
                net.donila.friend.home.HomeMemory.Home home = who.home().home();
                if (who.perished() || who.inFaint() || who.refusesHelp(player) || order.belongsTo(player.getUuid())
                    || (home != null && home.whose() != null && !home.whose().equals(player.getUuid()))) {
                    reply(player, new net.minecraft.text.TranslatableText("mcfriend.order.busy"));
                    return;
                }
                if (!order.startForHome(player.getUuid(), home == null ? null : home.whose(), target, quantity)) {
                    reply(player, new net.minecraft.text.TranslatableText("mcfriend.order.invalid"));
                    return;
                }
            }
            case CANCEL -> order.cancel(player.getUuid());
            case COLLECT -> {
                boolean hadOrder = order.occupied();
                order.collect(player);
                if (hadOrder && !order.occupied()) {
                    reply(player, new net.minecraft.text.TranslatableText("mcfriend.order.collected"));
                    return;
                }
            }
            case STATUS -> { }
        }
        reply(player, order.status());
    }
}
