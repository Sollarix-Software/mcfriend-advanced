package net.donila.friend.skills;
import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

final class HomeSkillPackets {
    private HomeSkillPackets() {}

    static void register() {
        var network = Platform.get().network();
        network.c2s(Buy.TYPE, Buy.CODEC);
        network.s2c(State.TYPE, State.CODEC);
        network.onServer(Buy.TYPE, (buy, context) -> context.execute(() -> HomeSkillNetwork.purchase(context.player(), buy.index())));
    }

    @ClientOnly
    static void receive() {
        Platform.get().network().onClient(State.TYPE, (state, context) ->
                context.execute(() -> HomeSkillNetwork.accept(state)));
    }

    static boolean supported(ServerPlayer player) {
        return Platform.get().canSend(player, State.TYPE);
    }

    @ClientOnly
    static boolean canBuy() { return Platform.get().canSendToServer(Buy.TYPE); }

    record Buy(int index) implements CustomPacketPayload {
        static final Type<Buy> TYPE = new Type<>(McFriend.id("home_skill_buy_v2"));
        static final StreamCodec<RegistryFriendlyByteBuf, Buy> CODEC = StreamCodec.of(
            (buf, buy) -> buf.writeByte(buy.index), buf -> new Buy(buf.readUnsignedByte()));
        @Override public Type<Buy> type() { return TYPE; }
    }

    record State(int learned, int reachable, int points, int buildingEarned) implements CustomPacketPayload {
        static final Type<State> TYPE = new Type<>(McFriend.id("home_skill_state_v2"));
        static final StreamCodec<RegistryFriendlyByteBuf, State> CODEC = StreamCodec.of(
            (buf, state) -> {
                buf.writeByte(state.learned);
                buf.writeShort(state.reachable);
                buf.writeVarInt(state.points);
                buf.writeByte(state.buildingEarned);
            },
            buf -> new State(buf.readUnsignedByte(), buf.readUnsignedShort(), buf.readVarInt(), buf.readUnsignedByte()));
        @Override public Type<State> type() { return TYPE; }
    }

}
