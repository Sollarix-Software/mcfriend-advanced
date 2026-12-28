package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.donila.friend.platform.Network;
import net.minecraft.server.level.ServerPlayer;

final class FriendshipPackets {
    private FriendshipPackets() {}

    static void register() {
        var network = Platform.get().network();
        network.c2s(new Network.Type<>(Buy.class, Buy.ID, buf -> new Buy(buf.readUnsignedByte())));
        network.s2c(new Network.Type<>(State.class, State.ID, State::read));
        network.onServer(Buy.class, (buy, context) -> context.server().execute(() -> FriendshipNetwork.purchase(context.player(), buy.index())));
    }

    @ClientOnly
    static void receive() {
        Platform.get().network().onClient(State.class, (state, context) ->
                context.execute(() -> FriendshipNetwork.accept(state)));
    }

    static boolean supported(ServerPlayer player) {
        return Platform.get().canSend(player, State.ID);
    }

    @ClientOnly
    static boolean canBuy() { return Platform.get().canSendToServer(Buy.ID); }

    record Buy(int index) implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("friendship_buy");
        public ResourceLocation id() { return ID; }
        public void write(FriendlyByteBuf buf) { buf.writeByte(index); }
    }

    record State(int learned, int reachable, int earned, int points, int share, boolean unlocked)
        implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("friendship_state");
        public ResourceLocation id() { return ID; }
        public void write(FriendlyByteBuf buf) {
            buf.writeShort(learned);
            buf.writeShort(reachable);
            buf.writeByte(earned);
            buf.writeByte(points);
            buf.writeByte(share);
            buf.writeBoolean(unlocked);
        }
        static State read(FriendlyByteBuf buf) {
            return new State(buf.readUnsignedShort(), buf.readUnsignedShort(), buf.readUnsignedByte(),
                buf.readUnsignedByte(), buf.readUnsignedByte(), buf.readBoolean());
        }
    }

}
