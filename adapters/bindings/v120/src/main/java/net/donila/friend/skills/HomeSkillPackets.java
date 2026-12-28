package net.donila.friend.skills;
import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.donila.friend.platform.Network;
import net.minecraft.server.level.ServerPlayer;

final class HomeSkillPackets {
    private HomeSkillPackets() {}

    static void register() {
        var network = Platform.get().network();
        network.c2s(Buy.TYPE);
        network.s2c(State.TYPE);
        network.onServer(Buy.class, (buy, context) -> context.execute(() -> HomeSkillNetwork.purchase(context.player(), buy.index())));
    }

    @ClientOnly
    static void receive() {
        Platform.get().network().onClient(State.class, (state, context) ->
                context.execute(() -> HomeSkillNetwork.accept(state)));
    }

    static boolean supported(ServerPlayer player) {
        return Platform.get().canSend(player, State.ID);
    }

    @ClientOnly
    static boolean canBuy() { return Platform.get().canSendToServer(Buy.ID); }

    record Buy(int index) implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("home_skill_buy");
        static final Network.Type<Buy> TYPE = new Network.Type<>(Buy.class, ID, buf -> new Buy(buf.readUnsignedByte()));
        @Override public ResourceLocation id() { return ID; }
        @Override public void write(FriendlyByteBuf buf) { buf.writeByte(index); }
    }

    record State(int learned, int reachable, int points, int buildingEarned) implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("home_skill_state_v2");
        static final Network.Type<State> TYPE = new Network.Type<>(State.class, ID,
            buf -> new State(buf.readUnsignedByte(), buf.readUnsignedShort(), buf.readVarInt(), buf.readUnsignedByte()));
        @Override public ResourceLocation id() { return ID; }
        @Override public void write(FriendlyByteBuf buf) {
            buf.writeByte(learned);
            buf.writeShort(reachable);
            buf.writeVarInt(points);
            buf.writeByte(buildingEarned);
        }
    }

}
