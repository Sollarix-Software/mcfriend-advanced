package net.donila.friend.task;

import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.donila.friend.platform.Platform;
import net.minecraft.network.FriendlyByteBuf;

public record CraftingOrderRequest(Action action, String item, int quantity) implements WirePacket {
    public enum Action { START, STATUS, CANCEL, COLLECT }

    public static final PacketKind<CraftingOrderRequest> KIND = new PacketKind<>(
        CraftingOrderRequest.class, McFriend.id("crafting_order"), (buf, packet) -> packet.write(buf), CraftingOrderRequest::read);

    @Override public PacketKind<?> kind() { return KIND; }

    public static void register() {
        Platform.get().events().serverStopped(server -> OrderPlanner.clearIndex());
        KIND.c2s();
        KIND.onServer((request, context) -> context.execute(() -> OrderRequests.handle(context.player(), request)));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeEnum(action);
        buf.writeUtf(item, 128);
        buf.writeVarInt(quantity);
    }

    private static CraftingOrderRequest read(FriendlyByteBuf buf) {
        return new CraftingOrderRequest(buf.readEnum(Action.class), buf.readUtf(128), buf.readVarInt());
    }
}
