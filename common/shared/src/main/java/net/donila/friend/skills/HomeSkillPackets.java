package net.donila.friend.skills;

import net.donila.friend.platform.PacketProtocol;
import net.donila.friend.platform.PacketKind;
import net.donila.friend.platform.WirePacket;
import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

final class HomeSkillPackets {
    private HomeSkillPackets() {}

    static void register() {
        Buy.KIND.c2s();
        State.KIND.s2c();
        Buy.KIND.onServer((buy, context) ->
                context.execute(() -> HomeSkillNetwork.purchase(context.player(), buy.index())));
    }

    @ClientOnly
    static void receive() {
        State.KIND.onClient((state, context) ->
                context.execute(() -> HomeSkillNetwork.accept(state)));
    }

    static boolean supported(ServerPlayer player) {
        return State.KIND.canSend(player);
    }

    @ClientOnly
    static boolean canBuy() { return Buy.KIND.canSendToServer(); }

    record Buy(int index) implements WirePacket {
        public static final PacketKind<Buy> KIND = new PacketKind<>(
            Buy.class, McFriend.id(PacketProtocol.HOME_BUY), (buf, packet) -> packet.write(buf), buf -> new Buy(buf.readUnsignedByte()));

        @Override public PacketKind<?> kind() { return KIND; }
        public void write(FriendlyByteBuf buf) { buf.writeByte(index); }
    }

    record State(int learned, int reachable, int points, int buildingEarned) implements WirePacket {
        public static final PacketKind<State> KIND = new PacketKind<>(
            State.class, McFriend.id("home_skill_state_v2"), (buf, packet) -> packet.write(buf), State::read);

        @Override public PacketKind<?> kind() { return KIND; }

        public void write(FriendlyByteBuf buf) {
            buf.writeByte(learned);
            buf.writeShort(reachable);
            buf.writeVarInt(points);
            buf.writeByte(buildingEarned);
        }

        static State read(FriendlyByteBuf buf) {
            return new State(buf.readUnsignedByte(), buf.readUnsignedShort(), buf.readVarInt(), buf.readUnsignedByte());
        }
    }
}
