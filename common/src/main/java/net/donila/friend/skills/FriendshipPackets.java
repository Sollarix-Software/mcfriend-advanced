package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

final class FriendshipPackets {
    private FriendshipPackets() {}

    static void register() {
        var network = Platform.get().network();
        network.c2s(Buy.TYPE, Buy.CODEC);
        network.s2c(State.TYPE, State.CODEC);
        network.onServer(Buy.TYPE, (buy, context) -> context.execute(() -> FriendshipNetwork.purchase(context.player(), buy.index())));
    }

    @ClientOnly
    static void receive() {
        Platform.get().network().onClient(State.TYPE, (state, context) ->
                context.execute(() -> FriendshipNetwork.accept(state)));
    }

    static boolean supported(ServerPlayer player) {
        return Platform.get().canSend(player, State.TYPE);
    }

    @ClientOnly
    static boolean canBuy() { return Platform.get().canSendToServer(Buy.TYPE); }

    record Buy(int index) implements CustomPacketPayload {
        static final Type<Buy> TYPE = new Type<>(McFriend.id("friendship_buy_v2"));
        static final StreamCodec<RegistryFriendlyByteBuf, Buy> CODEC = StreamCodec.of(
            (buf, buy) -> buf.writeByte(buy.index), buf -> new Buy(buf.readUnsignedByte()));

        @Override
        public Type<Buy> type() {
            return TYPE;
        }
    }

    record State(int learned, int reachable, int earned, int points, int share, boolean unlocked)
        implements CustomPacketPayload {
        static final Type<State> TYPE = new Type<>(McFriend.id("friendship_state"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of(
            (buf, state) -> {
                buf.writeShort(state.learned);
                buf.writeShort(state.reachable);
                buf.writeByte(state.earned);
                buf.writeByte(state.points);
                buf.writeByte(state.share);
                buf.writeBoolean(state.unlocked);
            },
            buf -> new State(buf.readUnsignedShort(), buf.readUnsignedShort(), buf.readUnsignedByte(),
                buf.readUnsignedByte(), buf.readUnsignedByte(), buf.readBoolean()));

        @Override
        public Type<State> type() {
            return TYPE;
        }
    }

}
