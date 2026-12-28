package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.platform.Platform;
import net.minecraft.network.FriendlyByteBuf;
import net.donila.friend.platform.Network;
import net.minecraft.resources.ResourceLocation;

public record CraftingOrderRequest(Action action, String item, int quantity) implements Network.Payload {
    public enum Action { START, STATUS, CANCEL, COLLECT }

    public static final ResourceLocation ID = McFriend.id("crafting_order");

    public static ResourceLocation channel() { return ID; }

    public static void register() {
        Platform.get().events().serverStopped(server -> OrderPlanner.clearIndex());
        var network = Platform.get().network();
        network.c2s(new Network.Type<>(CraftingOrderRequest.class, ID, CraftingOrderRequest::read));
        network.onServer(CraftingOrderRequest.class, (request, context) ->
                context.server().execute(() -> OrderRequests.handle(context.player(), request)));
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
}
