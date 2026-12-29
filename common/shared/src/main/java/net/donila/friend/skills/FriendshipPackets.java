package net.donila.friend.skills;

import net.donila.friend.platform.PacketProtocol;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

final class FriendshipPackets {
    private FriendshipPackets() {}

    static void register() {
        Buy.KIND.c2s();
        State.KIND.s2c();
        Buy.KIND.onServer((buy, context) ->
                context.execute(() -> FriendshipNetwork.purchase(context.player(), buy.index())));
    }

    @ClientOnly
    static void receive() {
        State.KIND.onClient((state, context) ->
                context.execute(() -> FriendshipNetwork.accept(state)));
    }

    static boolean supported(ServerPlayer player) {
        return State.KIND.canSend(player);
    }

    @ClientOnly
    static boolean canBuy() { return Buy.KIND.canSendToServer(); }

    record Buy(int index) implements WirePacket {
        public static final PacketKind<Buy> KIND = new PacketKind<>(
            Buy.class, McFriend.id(PacketProtocol.FRIENDSHIP_BUY), (buf, packet) -> packet.write(buf), buf -> new Buy(buf.readUnsignedByte()));

        @Override public PacketKind<?> kind() { return KIND; }
        public void write(FriendlyByteBuf buf) { buf.writeByte(index); }
    }

    record State(int learned, int reachable, int earned, int points, int share, boolean unlocked)
        implements WirePacket {
        public static final PacketKind<State> KIND = new PacketKind<>(
            State.class, McFriend.id("friendship_state"), (buf, packet) -> packet.write(buf), State::read);

        @Override public PacketKind<?> kind() { return KIND; }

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
