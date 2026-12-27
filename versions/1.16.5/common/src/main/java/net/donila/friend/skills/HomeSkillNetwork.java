package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.nbt.NbtCompound;
import net.donila.friend.net.PacketCodec;
import net.donila.friend.net.CustomPayload;
import net.donila.friend.platform.Network;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

public final class HomeSkillNetwork {
    private static volatile State client;
    private static State sent;
    private static int ticks;

    private HomeSkillNetwork() {}

    public static void register() {
        Network network = Platform.get().network();
        network.c2s(Buy.TYPE, Buy.CODEC);
        network.s2c(State.TYPE, State.CODEC);
        network.onServer(Buy.TYPE, (buy, context) -> context.execute(() -> {
            if (context.player().isAlive() && !context.player().isSpectator()
                    && SkillRules.buy(buy.branch, buy.node)) broadcast(context.server());
            else send(context.player(), snapshot());
        }));
        Platform.get().events().playerJoin((player, server) -> send(player, snapshot()));
        Platform.get().events().serverTickEnd(server -> {
            if (++ticks % 20 == 0) broadcast(server);
        });
        Platform.get().events().serverStopped(server -> sent = null);
    }

    @ClientOnly
    public static void registerClient() {
        Platform.get().network().onClient(State.TYPE, (state, context) -> context.execute(() -> {
            WorldSkills.receive(state.data);
            client = state;
        }));
        Platform.get().client().playDisconnect((handler, minecraft) -> {
            client = null;
            WorldSkills.receive(null);
        });
    }

    private static State snapshot() {
        int learned = 0;
        int reachable = 0;
        for (int i = 0; i < BoryaSkills.homeSkillCount(); i++) {
            String id = BoryaSkills.homeSkill(i);
            if (serverLearned(id)) learned |= 1 << i;
            if (serverReachable(id)) reachable |= 1 << i;
        }
        return new State(learned, reachable, BoryaProgress.points(), BuildingProgress.earned(),
                WorldSkills.get().writeNbt(new NbtCompound()));
    }

    private static void broadcast(MinecraftServer server) {
        State state = snapshot();
        if (state.equals(sent)) return;
        sent = state;
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) send(player, state);
    }

    private static void send(ServerPlayerEntity player, State state) {
        if (Platform.get().canSend(player, State.TYPE)) Platform.get().sendToPlayer(player, state);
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
        int available = BuildingProgress.upgrade(id) ? buildingPoints() : points(BoryaProgress.points());
        if (index < 0 || !reachable(id) || available <= 0
                || !Platform.get().canSendToServer(Buy.TYPE)) return false;
        return buy(OpenSkills.BORYA, id);
    }

    @ClientOnly
    public static boolean buy(String branch, String node) {
        if (!Platform.get().canSendToServer(Buy.TYPE)) return false;
        Platform.get().sendToServer(new Buy(branch, node));
        return true;
    }

    private static boolean has(int mask, String id) {
        int index = BoryaSkills.homeSkillIndex(id);
        return index >= 0 && (mask & (1 << index)) != 0;
    }

    private record Buy(String branch, String node) implements CustomPayload {
        static final CustomPayload.Id<Buy> TYPE = new CustomPayload.Id<>(McFriend.id("skill_buy_v4"));
        static final PacketCodec<PacketByteBuf, Buy> CODEC = PacketCodec.ofStatic(
            (buf, buy) -> {
                buf.writeString(buy.branch, 32);
                buf.writeString(buy.node, 32);
            }, buf -> new Buy(buf.readString(32), buf.readString(32)));
        @Override public CustomPayload.Id<Buy> getId() { return TYPE; }
    }

    private record State(int learned, int reachable, int points, int buildingEarned, NbtCompound data) implements CustomPayload {
        static final CustomPayload.Id<State> TYPE = new CustomPayload.Id<>(McFriend.id("skill_state_v4"));
        static final PacketCodec<PacketByteBuf, State> CODEC = PacketCodec.ofStatic(
            (buf, state) -> {
                buf.writeShort(state.learned);
                buf.writeShort(state.reachable);
                buf.writeVarInt(state.points);
                buf.writeByte(state.buildingEarned);
                buf.writeNbt(state.data);
            },
            buf -> new State(buf.readUnsignedShort(), buf.readUnsignedShort(), buf.readVarInt(), buf.readUnsignedByte(),
                java.util.Objects.requireNonNull(buf.readNbt())));
        @Override public CustomPayload.Id<State> getId() { return TYPE; }
    }
}
