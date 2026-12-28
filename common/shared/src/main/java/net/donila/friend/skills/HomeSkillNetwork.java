package net.donila.friend.skills;

import net.donila.friend.skills.HomeSkillPackets.Buy;
import net.donila.friend.skills.HomeSkillPackets.State;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class HomeSkillNetwork extends HomeSkillView {
    private static final int TACZ_AVAILABLE = 1 << 8;
    private static final Sent<State> sent = new Sent<>();
    private static int ticks;

    private HomeSkillNetwork() {}

    public static void register() {
        HomeSkillPackets.register();
        Platform.get().events().playerDisconnect((player, server) -> sent.remove(player.getUUID()));
        Platform.get().events().playerJoin((player, server) -> refresh(player, true));
        Platform.get().events().serverTickEnd(server -> {
            if ((SkillSync.LIVE_RECORD ? ++ticks : server.getTickCount()) % 20 == 0) broadcast(server);
        });
        Platform.get().events().serverStopped(server -> sent.clear());
    }

    @ClientOnly
    public static void registerClient() {
        HomeSkillPackets.receive();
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

    static void send(ServerPlayer player, boolean force) { refresh(player, force); }

    static void refresh(ServerPlayer player, boolean force) {
        if (!SkillSync.LIVE_RECORD && !HomeSkillPackets.supported(player)) return;
        try (WorldSkills.Scope scope = WorldSkills.activate(player)) {
            State data = snapshot();
            if (sent.update(player.getUUID(), data, force) && HomeSkillPackets.supported(player)) {
                Platform.get().sendToPlayer(player, data);
            }
        }
    }

    static void accept(State state) {
        client = new Values(state.learned(), state.reachable(), state.points(), state.buildingEarned());
    }

    static void purchase(ServerPlayer player, int index) {
        String id = BoryaSkills.homeSkill(index);
        SkillSync.purchaseBranch(player, OpenSkills.BORYA, id, HomeSkillNetwork::broadcast,
            () -> refresh(player, true));
    }

    @ClientOnly
    public static boolean buy(String id) {
        int index = BoryaSkills.homeSkillIndex(id);
        if (!affordable(id, index, BoryaProgress.points())
                || !HomeSkillPackets.canBuy()) return false;
        Platform.get().sendToServer(new Buy(index));
        return true;
    }
}
