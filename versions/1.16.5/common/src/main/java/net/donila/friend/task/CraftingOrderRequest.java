package net.donila.friend.task;
import java.util.UUID;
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
        REQUESTS.handle(player, player.getUuid(), player.isSpectator(), player.isAlive(), action, item, quantity);
    }

    private static final OrderConversation<ServerPlayerEntity> REQUESTS = new OrderConversation<ServerPlayerEntity>() {
        BoryaEntity selection(ServerPlayerEntity player) { return Wheel.takeSelection(player); }
        double distance(ServerPlayerEntity player, BoryaEntity who) {
            return who.getEntityWorld() == player.getEntityWorld() ? player.squaredDistanceTo(who) : Double.POSITIVE_INFINITY;
        }
        boolean refuses(BoryaEntity who, ServerPlayerEntity player) { return who.refusesHelp(player); }
        void refund(CraftingOrder order, UUID owner, ServerPlayerEntity player) { order.claimRefund(owner, player.inventory); }
        void collect(CraftingOrder order, ServerPlayerEntity player) { order.collect(player); }
        boolean start(CraftingOrder order, UUID owner, UUID resident, String item, int count) {
            Identifier id = Identifier.tryParse(item);
            return order.startForHome(owner, resident, id == null ? Items.AIR : Registry.ITEM.get(id), count);
        }
        void respond(ServerPlayerEntity player, String key) { reply(player, new net.minecraft.text.TranslatableText(key)); }
        void status(ServerPlayerEntity player, CraftingOrder order) { reply(player, order.status()); }
    };
}
