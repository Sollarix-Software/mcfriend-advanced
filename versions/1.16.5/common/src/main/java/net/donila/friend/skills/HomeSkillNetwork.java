package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.List;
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
        network.c2s(Shown.TYPE, Shown.CODEC);
        network.onServer(Shown.TYPE, (shown, context) -> context.execute(() -> {
            if (!context.player().isAlive() || context.player().isSpectator()) return;
            switch (shown.kind) {
                case TREE -> SkillRules.showTree(shown.branch, shown.walls, shown.nodes);
                case TIER -> SkillRules.showTier(shown.branch, shown.tier);
                case LOCK -> FightProgress.lockBroke(OpenSkills.fight());
                case PICKAXE -> {
                    if (MineProgress.take(MineProgress.PICKAXE)) MineProgress.showPickaxe();
                }
                case WINDOW -> MineProgress.windowMineOpens();
                case RETURN -> MineProgress.inGame();
            }
        }));
        network.onServer(Buy.TYPE, (buy, context) -> context.execute(() -> {
            ServerPlayerEntity player = context.player();
            if (context.server().getPlayerManager().getPlayer(player.getUuid()) != player) return;
            if (player.isAlive() && !player.isSpectator()
                    && SkillRules.buy(buy.branch, buy.node)) broadcast(context.server());
            else {
                String branch = OpenSkills.BORYA.equals(buy.branch) && BuildingProgress.upgrade(buy.node)
                    ? BuildingProgress.BRANCH : buy.branch;
                PurchaseFeedback.rejected(player, branch, buy.node);
                send(player, snapshot());
            }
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

    public enum Notice { TREE, TIER, LOCK, PICKAXE, WINDOW, RETURN }

    @ClientOnly
    public static void notice(Notice kind) {
        report(new Shown(kind, "", 0, List.of(), List.of()));
    }

    @ClientOnly
    public static void showTier(String branch, int tier) {
        report(new Shown(Notice.TIER, branch, tier, List.of(), List.of()));
    }

    @ClientOnly
    public static void showTree(String branch, List<Integer> walls, List<String> nodes) {
        if (walls.size() <= 8 && nodes.size() <= 32) {
            report(new Shown(Notice.TREE, branch, 0, new ArrayList<>(walls), new ArrayList<>(nodes)));
        }
    }

    @ClientOnly
    private static void report(Shown shown) {
        if (Platform.get().canSendToServer(Shown.TYPE)) Platform.get().sendToServer(shown);
    }

    private record Shown(Notice kind, String branch, int tier, List<Integer> walls, List<String> nodes) implements CustomPayload {
        static final CustomPayload.Id<Shown> TYPE = new CustomPayload.Id<>(McFriend.id("skill_shown_v4"));
        static final PacketCodec<PacketByteBuf, Shown> CODEC = PacketCodec.ofStatic(
            (buf, message) -> {
                buf.writeByte(message.kind.ordinal());
                buf.writeString(message.branch, 32);
                buf.writeByte(message.tier);
                buf.writeByte(message.walls.size());
                for (int wall : message.walls) buf.writeByte(wall);
                buf.writeByte(message.nodes.size());
                for (String node : message.nodes) buf.writeString(node, 32);
            }, buf -> {
                Notice kind = Notice.values()[bounded(buf, Notice.values().length - 1)];
                String branch = buf.readString(32);
                int tier = buf.readUnsignedByte();
                List<Integer> walls = new ArrayList<>();
                List<String> nodes = new ArrayList<>();
                for (int i = bounded(buf, 8); i > 0; i--) walls.add((int) buf.readUnsignedByte());
                for (int i = bounded(buf, 32); i > 0; i--) nodes.add(buf.readString(32));
                return new Shown(kind, branch, tier, walls, nodes);
            });

        private static int bounded(PacketByteBuf buf, int limit) {
            int value = buf.readUnsignedByte();
            if (value > limit) throw new io.netty.handler.codec.DecoderException("Invalid skill notice");
            return value;
        }

        @Override public CustomPayload.Id<Shown> getId() { return TYPE; }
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
