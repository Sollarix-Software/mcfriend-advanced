package net.donila.friend.skills;
import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class HomeSkillNetwork extends HomeSkillView {
    private static final int TACZ_AVAILABLE = 1 << 8;
    private static final Sent<State> sent = new Sent<>();

    private HomeSkillNetwork() {}

    public static void register() {
        var network = Platform.get().network();
        network.c2s(Buy.TYPE, Buy.CODEC);
        network.s2c(State.TYPE, State.CODEC);
        network.onServer(Buy.TYPE, (buy, context) -> context.execute(() -> {
            ServerPlayer player = context.player();
            if (!net.donila.friend.entity.Companions.connected(player)) return;
            String id = BoryaSkills.homeSkill(buy.index);
            try (var scope = WorldSkills.activate(player)) {
                if (!request(OpenSkills.BORYA, id, player.isAlive(), player.isSpectator())) {
                    PurchaseFeedback.rejected(player, rejectedBranch(OpenSkills.BORYA, id), id);
                }
            }
            SkillSync.afterPurchase(player);
        }));
        Platform.get().events().playerJoin((player, server) -> send(player, true));
        Platform.get().events().playerDisconnect((player, server) -> sent.remove(player.getUUID()));
        Platform.get().events().serverTickEnd(server -> {
            if (server.getTickCount() % 20 == 0) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) send(player, false);
            }
        });
        Platform.get().events().serverStopped(server -> sent.clear());
    }

    @ClientOnly
    public static void registerClient() {
        Platform.get().network().onClient(State.TYPE, (state, context) -> context.execute(() -> client = new Values(state.learned, state.reachable, state.points, state.buildingEarned)));
        Platform.get().client().playDisconnect((handler, minecraft) -> client = null);
    }

    private static State snapshot() {
        Values values = capture();
        int reachable = values.reachable();
        if (net.donila.friend.task.TaczCombat.available()) reachable |= TACZ_AVAILABLE;
        return new State(values.learned(), reachable, values.points(), values.buildingEarned());
    }

    public static boolean taczAvailable() {
        Values state = client;
        return state == null ? net.donila.friend.task.TaczCombat.available() : (state.reachable() & TACZ_AVAILABLE) != 0;
    }

    static void send(ServerPlayer player, boolean force) {
        if (!Platform.get().canSend(player, State.TYPE)) return;
        try (var scope = WorldSkills.activate(player)) {
            State state = snapshot();
            if (!sent.update(player.getUUID(), state, force)) return;
            Platform.get().sendToPlayer(player, state);
        }
    }

    @ClientOnly
    public static boolean buy(String id) {
        int index = BoryaSkills.homeSkillIndex(id);
        if (!affordable(id, index, BoryaProgress.points())
                || !Platform.get().canSendToServer(Buy.TYPE)) return false;
        Platform.get().sendToServer(new Buy(index));
        return true;
    }

    private record Buy(int index) implements CustomPacketPayload {
        static final Type<Buy> TYPE = new Type<>(McFriend.id("home_skill_buy_v2"));
        static final StreamCodec<RegistryFriendlyByteBuf, Buy> CODEC = StreamCodec.of(
            (buf, buy) -> buf.writeByte(buy.index), buf -> new Buy(buf.readUnsignedByte()));
        @Override public Type<Buy> type() { return TYPE; }
    }

    private record State(int learned, int reachable, int points, int buildingEarned) implements CustomPacketPayload {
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
