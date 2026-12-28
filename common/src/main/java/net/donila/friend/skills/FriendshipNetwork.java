package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Покупка узлов «Дружбы» только на сервере: клиент не тратит чужие очки. */
public final class FriendshipNetwork {
    private static volatile State client;
    private static final java.util.Map<java.util.UUID, State> sent = new java.util.HashMap<>();
    private static int ticks;

    private FriendshipNetwork() {
    }

    public static void register() {
        var network = Platform.get().network();
        network.c2s(Buy.TYPE, Buy.CODEC);
        network.s2c(State.TYPE, State.CODEC);
        network.onServer(Buy.TYPE, (buy, context) -> context.execute(() -> {
            String id = buy.index >= 0 && buy.index < FriendshipRules.NODES.size()
                ? FriendshipRules.NODES.get(buy.index) : null;
            ServerPlayer player = context.player();
            if (!net.donila.friend.entity.Companions.connected(player)) return;
            try (var scope = WorldSkills.activate(player)) {
                if (id == null || !player.isAlive() || player.isSpectator() || !SkillPurchases.buyFriendship(id)) {
                    PurchaseFeedback.rejected(player, FriendshipRules.BRANCH, id);
                }
            }
            SkillSync.afterPurchase(player);
        }));
        Platform.get().events().playerJoin((player, server) -> refresh(player, true));
        Platform.get().events().serverTickEnd(server -> {
            if (++ticks % 20 == 0) {
                broadcast(server);
            }
        });
        Platform.get().events().playerDisconnect((player, server) -> sent.remove(player.getUUID()));
        Platform.get().events().serverStopped(server -> sent.clear());
    }

    @ClientOnly
    public static void registerClient() {
        Platform.get().network().onClient(State.TYPE, (state, context) -> context.execute(() -> client = state));
        Platform.get().client().playDisconnect((handler, minecraft) -> client = null);
    }

    public static boolean learned(String id) {
        State state = client;
        if (state == null) {
            return FriendshipProgress.learned(id);
        }
        int index = FriendshipRules.NODES.indexOf(id);
        return index >= 0 && (state.learned & (1 << index)) != 0;
    }

    public static boolean reachable(String id) {
        State state = client;
        if (state == null) {
            return FriendshipProgress.reachable(id);
        }
        int index = FriendshipRules.NODES.indexOf(id);
        return index >= 0 && (state.reachable & (1 << index)) != 0;
    }

    public static int earned() {
        State state = client;
        return state == null ? FriendshipProgress.earned() : state.earned;
    }

    public static int points() {
        State state = client;
        return state == null ? FriendshipProgress.points() : state.points;
    }

    public static float share() {
        State state = client;
        return state == null ? FriendshipProgress.share() : state.share / 100.0F;
    }

    public static boolean unlocked() {
        State state = client;
        return state == null ? FriendshipProgress.unlocked() : state.unlocked;
    }

    @ClientOnly
    public static boolean buy(String id) {
        int index = FriendshipRules.NODES.indexOf(id);
        if (index < 0 || !reachable(id) || points() <= 0 || !Platform.get().canSendToServer(Buy.TYPE)) {
            return false;
        }
        Platform.get().sendToServer(new Buy(index));
        return true;
    }

    private static State snapshot() {
        int learned = 0;
        int reachable = 0;
        for (int i = 0; i < FriendshipRules.NODES.size(); i++) {
            String id = FriendshipRules.NODES.get(i);
            if (FriendshipProgress.learned(id)) {
                learned |= 1 << i;
            }
            if (FriendshipProgress.reachable(id)) {
                reachable |= 1 << i;
            }
        }
        return new State(learned, reachable, FriendshipProgress.earned(), FriendshipProgress.points(),
            Math.round(FriendshipProgress.share() * 100.0F), FriendshipProgress.unlocked());
    }

    private static void broadcast(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) refresh(player, false);
    }

    static void refresh(ServerPlayer player, boolean force) {
        try (var scope = WorldSkills.activate(player)) {
            State state = snapshot();
            if (!state.equals(sent.put(player.getUUID(), state)) || force) send(player, state);
        }
    }

    private static void send(ServerPlayer player, State state) {
        if (Platform.get().canSend(player, State.TYPE)) {
            Platform.get().sendToPlayer(player, state);
        }
    }

    private record Buy(int index) implements CustomPacketPayload {
        static final Type<Buy> TYPE = new Type<>(McFriend.id("friendship_buy_v2"));
        static final StreamCodec<RegistryFriendlyByteBuf, Buy> CODEC = StreamCodec.of(
            (buf, buy) -> buf.writeByte(buy.index), buf -> new Buy(buf.readUnsignedByte()));

        @Override
        public Type<Buy> type() {
            return TYPE;
        }
    }

    private record State(int learned, int reachable, int earned, int points, int share, boolean unlocked)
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
