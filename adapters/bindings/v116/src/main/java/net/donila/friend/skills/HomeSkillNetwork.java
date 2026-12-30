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

public final class HomeSkillNetwork extends HomeSkillView {
    private static final Sent<State> sent = new Sent<>();
    private static int ticks;

    private HomeSkillNetwork() {}

    public static void register() {
        Network network = Platform.get().network();
        network.c2s(Buy.TYPE, Buy.CODEC);
        network.s2c(State.TYPE, State.CODEC);
        network.c2s(Shown.TYPE, Shown.CODEC);
        network.onServer(Shown.TYPE, (shown, context) -> context.execute(() -> {
            if (context.server().getPlayerManager().getPlayer(context.player().getUuid()) != context.player()) return;
            try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(context.player())) {
                if (!context.player().isAlive() || context.player().isSpectator()
                        || !net.donila.friend.entity.SharedAccess.skills(context.server(), context.player().getUuid())) return;
                acknowledge(shown.kind, shown.branch, shown.tier, shown.walls, shown.nodes);
            }
        }));
        network.onServer(Buy.TYPE, (buy, context) -> context.execute(() -> {
            try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(context.player())) {
                ServerPlayerEntity player = context.player();
                if (context.server().getPlayerManager().getPlayer(player.getUuid()) != player) return;
                if (net.donila.friend.entity.SharedAccess.skills(context.server(), player.getUuid())
                        && request(buy.branch, buy.node, player.isAlive(), player.isSpectator())) broadcast(context.server());
                else {
                    String branch = rejectedBranch(buy.branch, buy.node);
                    PurchaseFeedback.rejected(player, branch, buy.node);
                    refresh(player, true);
                }
            }
        }));
        Platform.get().events().playerDisconnect((player, server) -> sent.remove(player.getUuid()));
        Platform.get().events().playerJoin((player, server) -> refresh(player, true));
        Platform.get().events().serverTickEnd(server -> {
            if (++ticks % 20 == 0) broadcast(server);
        });
        Platform.get().events().serverStopped(server -> sent.clear());
    }

    @ClientOnly
    public static void registerClient() {
        Platform.get().network().onClient(State.TYPE, (state, context) -> context.execute(() -> {
            net.donila.friend.client.ModSettingsScreen.companionMode(state.data.getBoolean("PersonalCompanions"));
            WorldSkills.receive(state.data);
            client = new Values(state.learned, state.reachable, state.points, state.buildingEarned);
        }));
        Platform.get().client().playDisconnect((handler, minecraft) -> {
            client = null;
            WorldSkills.receive(null);
        });
    }

    private static State snapshot() {
        Values values = capture();
        int reachable = values.reachable();
        return new State(values.learned(), reachable, values.points(), values.buildingEarned(),
                WorldSkills.get().writeNbt(new NbtCompound()));
    }

    private static void broadcast(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) refresh(player, false);
    }

    public static void sendNow(ServerPlayerEntity player) { refresh(player, true); }

    private static void refresh(ServerPlayerEntity player, boolean force) {
        try (WorldSkills.Scope scope = WorldSkills.activate(player)) {
            State data = snapshot();
            data.data.putBoolean("PersonalCompanions", net.donila.friend.entity.Companions.personal(player.getServer()));
            if (sent.update(player.getUuid(), data, force)) send(player, data);
        }
    }

    private static void send(ServerPlayerEntity player, State state) {
        if (Platform.get().canSend(player, State.TYPE)) Platform.get().sendToPlayer(player, state);
    }

    @ClientOnly
    public static boolean buy(String id) {
        int index = BoryaSkills.homeSkillIndex(id);
        if (!affordable(id, index, points(BoryaProgress.points()))
                || !Platform.get().canSendToServer(Buy.TYPE)) return false;
        return buy(OpenSkills.BORYA, id);
    }

    @ClientOnly
    public static boolean buy(String branch, String node) {
        if (!Platform.get().canSendToServer(Buy.TYPE)) return false;
        Platform.get().sendToServer(new Buy(branch, node));
        return true;
    }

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
