package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.platform.Platform;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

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
        network.onServer(TYPE, (request, context) -> context.execute(() -> OrderRequests.handle(context.player(), request)));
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
}
