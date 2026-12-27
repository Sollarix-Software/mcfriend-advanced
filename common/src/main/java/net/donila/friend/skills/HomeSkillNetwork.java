package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public final class HomeSkillNetwork {
    private static final int TACZ_AVAILABLE = 1 << 8;
    private static volatile State client;
    private static final java.util.Map<java.util.UUID, State> SENT = new java.util.HashMap<>();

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
                boolean building = BuildingProgress.upgrade(id);
                boolean bought = id != null && player.isAlive() && !player.isSpectator()
                    && (building ? BuildingProgress.buy(id) : BoryaProgress.take2(id));
                if (!bought) {
                    PurchaseFeedback.rejected(player, building ? BuildingProgress.BRANCH : OpenSkills.BORYA, id);
                }
            }
            SkillSync.afterPurchase(player);
        }));
        Platform.get().events().playerJoin((player, server) -> send(player, true));
        Platform.get().events().playerDisconnect((player, server) -> SENT.remove(player.getUUID()));
        Platform.get().events().serverTickEnd(server -> {
            if (server.getTickCount() % 20 == 0) {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) send(player, false);
            }
        });
        Platform.get().events().serverStopped(server -> SENT.clear());
    }

    @ClientOnly
    public static void registerClient() {
        Platform.get().network().onClient(State.TYPE, (state, context) -> context.execute(() -> client = state));
        Platform.get().client().playDisconnect((handler, minecraft) -> client = null);
    }

    private static State snapshot() {
        int learned = 0;
        int reachable = 0;
        for (int i = 0; i < BoryaSkills.homeSkillCount(); i++) {
            String id = BoryaSkills.homeSkill(i);
            if (serverLearned(id)) learned |= 1 << i;
            if (serverReachable(id)) reachable |= 1 << i;
        }
        if (net.donila.friend.task.TaczCombat.available()) reachable |= TACZ_AVAILABLE;
        return new State(learned, reachable, BoryaProgress.points(), BuildingProgress.earned());
    }

    public static boolean taczAvailable() {
        State state = client;
        return state == null ? net.donila.friend.task.TaczCombat.available() : (state.reachable & TACZ_AVAILABLE) != 0;
    }

    static void send(ServerPlayer player, boolean force) {
        if (!Platform.get().canSend(player, State.TYPE)) return;
        try (var scope = WorldSkills.activate(player)) {
            State state = snapshot();
            if (!force && state.equals(SENT.get(player.getUUID()))) return;
            SENT.put(player.getUUID(), state);
            Platform.get().sendToPlayer(player, state);
        }
    }

    private static boolean serverLearned(String id) {
        return BuildingProgress.upgrade(id) ? BuildingProgress.learned(id) : BoryaSkills.learned(id);
    }

    private static boolean serverReachable(String id) {
        return BuildingProgress.upgrade(id) ? BuildingProgress.reachable(id) : BoryaProgress.reachable(id);
    }

    public static int buildingEarned() {
        State state = client;
        return state == null ? BuildingProgress.earned() : state.buildingEarned;
    }

    public static int buildingPoints() {
        State state = client;
        if (state == null) {
            return BuildingProgress.points();
        }
        int spent = (has(state.learned, BoryaSkills.BUILD_I) ? 1 : 0)
            + (has(state.learned, BoryaSkills.BUILD_II) ? 1 : 0);
        return Math.max(0, state.buildingEarned - spent);
    }

    public static boolean learned(String id) {
        State state = client;
        return state == null ? serverLearned(id) : has(state.learned, id);
    }

    public static boolean reachable(String id) {
        State state = client;
        return state == null ? serverReachable(id) : has(state.reachable, id);
    }

    public static int points(int fallback) {
        State state = client;
        return state == null ? fallback : state.points;
    }

    public static int slots() {
        if (learned(BoryaSkills.BAG_III)) return 27;
        return learned(BoryaSkills.BAG_II) ? 18 : 9;
    }

    @ClientOnly
    public static boolean buy(String id) {
        int index = BoryaSkills.homeSkillIndex(id);
        int available = BuildingProgress.upgrade(id) ? buildingPoints() : BoryaProgress.points();
        if (index < 0 || !reachable(id) || available <= 0
                || !Platform.get().canSendToServer(Buy.TYPE)) return false;
        Platform.get().sendToServer(new Buy(index));
        return true;
    }

    private static boolean has(int mask, String id) {
        int index = BoryaSkills.homeSkillIndex(id);
        return index >= 0 && (mask & (1 << index)) != 0;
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
