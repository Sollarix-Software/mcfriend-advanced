package net.donila.friend.skills;
import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.donila.friend.platform.Network;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class HomeSkillNetwork extends HomeSkillView {
    private static final int TACZ_AVAILABLE = 1 << 8;
    private static final Sent<State> sent = new Sent<>();
    private static int ticks;

    private HomeSkillNetwork() {}

    public static void register() {
        var network = Platform.get().network();
        network.c2s(Buy.TYPE);
        network.s2c(State.TYPE);
        network.onServer(Buy.class, (buy, context) -> context.execute(() -> {
            try (net.donila.friend.skills.WorldSkills.Scope scope = net.donila.friend.skills.WorldSkills.activate(context.player())) {
                ServerPlayer player = context.player();
                if (context.server().getPlayerList().getPlayer(player.getUUID()) != player) return;
                String id = BoryaSkills.homeSkill(buy.index);
                if (request(OpenSkills.BORYA, id, player.isAlive(), player.isSpectator())) broadcast(context.server());
                else {
                    PurchaseFeedback.rejected(player, rejectedBranch(OpenSkills.BORYA, id), id);
                    refresh(player, true);
                }
                SkillSync.sendNow(player);
            }
        }));
        Platform.get().events().playerDisconnect((player, server) -> sent.remove(player.getUUID()));
        Platform.get().events().playerJoin((player, server) -> refresh(player, true));
        Platform.get().events().serverTickEnd(server -> {
            if (++ticks % 20 == 0) broadcast(server);
        });
        Platform.get().events().serverStopped(server -> sent.clear());
    }

    @ClientOnly
    public static void registerClient() {
        Platform.get().network().onClient(State.class, (state, context) -> context.execute(() -> client = new Values(state.learned, state.reachable, state.points, state.buildingEarned)));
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

    static void refresh(ServerPlayer player) {
        refresh(player, true);
    }

    private static void broadcast(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) refresh(player, false);
    }

    private static void refresh(ServerPlayer player, boolean force) {
        try (WorldSkills.Scope scope = WorldSkills.activate(player)) {
            State data = snapshot();
            if (sent.update(player.getUUID(), data, force)) send(player, data);
        }
    }

    private static void send(ServerPlayer player, State state) {
        if (Platform.get().canSend(player, State.ID)) Platform.get().sendToPlayer(player, state);
    }

    @ClientOnly
    public static boolean buy(String id) {
        int index = BoryaSkills.homeSkillIndex(id);
        if (!affordable(id, index, BoryaProgress.points())
                || !Platform.get().canSendToServer(Buy.ID)) return false;
        Platform.get().sendToServer(new Buy(index));
        return true;
    }

    private record Buy(int index) implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("home_skill_buy");
        static final Network.Type<Buy> TYPE = new Network.Type<>(Buy.class, ID, buf -> new Buy(buf.readUnsignedByte()));
        @Override public ResourceLocation id() { return ID; }
        @Override public void write(FriendlyByteBuf buf) { buf.writeByte(index); }
    }

    private record State(int learned, int reachable, int points, int buildingEarned) implements Network.Payload {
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
