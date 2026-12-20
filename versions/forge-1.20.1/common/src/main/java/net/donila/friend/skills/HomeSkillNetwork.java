package net.donila.friend.skills;

import net.donila.friend.McFriend;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.donila.friend.platform.Network;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class HomeSkillNetwork {
    private static final int TACZ_AVAILABLE = 1 << 7;
    private static volatile State client;
    private static State sent;
    private static int ticks;

    private HomeSkillNetwork() {}

    public static void register() {
        var network = Platform.get().network();
        network.c2s(Buy.TYPE);
        network.s2c(State.TYPE);
        network.onServer(Buy.class, (buy, context) -> context.execute(() -> {
            String id = BoryaSkills.homeSkill(buy.index);
            if (id != null && BoryaProgress.take2(id)) broadcast(context.server());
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
        Platform.get().network().onClient(State.class, (state, context) -> context.execute(() -> client = state));
        Platform.get().client().playDisconnect((handler, minecraft) -> client = null);
    }

    private static State snapshot() {
        int learned = 0;
        int reachable = 0;
        for (int i = 0; i < BoryaSkills.homeSkillCount(); i++) {
            String id = BoryaSkills.homeSkill(i);
            if (BoryaSkills.learned(id)) learned |= 1 << i;
            if (BoryaProgress.reachable(id)) reachable |= 1 << i;
        }
        if (net.donila.friend.task.TaczCombat.available()) reachable |= TACZ_AVAILABLE;
        return new State(learned, reachable, BoryaProgress.points());
    }

    public static boolean taczAvailable() {
        State state = client;
        return state == null ? net.donila.friend.task.TaczCombat.available() : (state.reachable & TACZ_AVAILABLE) != 0;
    }

    private static void broadcast(MinecraftServer server) {
        State state = snapshot();
        if (state.equals(sent)) return;
        sent = state;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) send(player, state);
    }

    private static void send(ServerPlayer player, State state) {
        if (Platform.get().canSend(player, State.ID)) Platform.get().sendToPlayer(player, state);
    }

    public static boolean learned(String id) {
        State state = client;
        return state == null ? BoryaSkills.learned(id) : has(state.learned, id);
    }

    public static boolean reachable(String id) {
        State state = client;
        return state == null ? BoryaProgress.reachable(id) : has(state.reachable, id);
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
        if (index < 0 || !reachable(id) || points(BoryaProgress.points()) <= 0
                || !Platform.get().canSendToServer(Buy.ID)) return false;
        Platform.get().sendToServer(new Buy(index));
        return true;
    }

    private static boolean has(int mask, String id) {
        int index = BoryaSkills.homeSkillIndex(id);
        return index >= 0 && (mask & (1 << index)) != 0;
    }

    private record Buy(int index) implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("home_skill_buy");
        static final Network.Type<Buy> TYPE = new Network.Type<>(Buy.class, ID, buf -> new Buy(buf.readUnsignedByte()));
        @Override public ResourceLocation id() { return ID; }
        @Override public void write(FriendlyByteBuf buf) { buf.writeByte(index); }
    }

    private record State(int learned, int reachable, int points) implements Network.Payload {
        static final ResourceLocation ID = McFriend.id("home_skill_state");
        static final Network.Type<State> TYPE = new Network.Type<>(State.class, ID,
            buf -> new State(buf.readUnsignedByte(), buf.readUnsignedByte(), buf.readVarInt()));
        @Override public ResourceLocation id() { return ID; }
        @Override public void write(FriendlyByteBuf buf) {
            buf.writeByte(learned);
            buf.writeByte(reachable);
            buf.writeVarInt(points);
        }
    }
}
