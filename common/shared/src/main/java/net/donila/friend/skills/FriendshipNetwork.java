package net.donila.friend.skills;

import net.donila.friend.skills.FriendshipPackets.Buy;
import net.donila.friend.skills.FriendshipPackets.State;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.Platform;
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
        FriendshipPackets.register();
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
        FriendshipPackets.receive();
        Platform.get().client().playDisconnect((handler, minecraft) -> client = null);
    }

    public static boolean learned(String id) {
        State state = client;
        if (state == null) {
            return FriendshipProgress.learned(id);
        }
        int index = FriendshipRules.NODES.indexOf(id);
        return index >= 0 && (state.learned() & (1 << index)) != 0;
    }

    public static boolean reachable(String id) {
        State state = client;
        if (state == null) {
            return FriendshipProgress.reachable(id);
        }
        int index = FriendshipRules.NODES.indexOf(id);
        return index >= 0 && (state.reachable() & (1 << index)) != 0;
    }

    public static int earned() {
        State state = client;
        return state == null ? FriendshipProgress.earned() : state.earned();
    }

    public static int points() {
        State state = client;
        return state == null ? FriendshipProgress.points() : state.points();
    }

    public static float share() {
        State state = client;
        return state == null ? FriendshipProgress.share() : state.share() / 100.0F;
    }

    public static boolean unlocked() {
        State state = client;
        return state == null ? FriendshipProgress.unlocked() : state.unlocked();
    }

    @ClientOnly
    public static boolean buy(String id) {
        int index = FriendshipRules.NODES.indexOf(id);
        if (index < 0 || !reachable(id) || points() <= 0 || !FriendshipPackets.canBuy()) {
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
            if ((!state.equals(sent.put(player.getUUID(), state)) || force) && FriendshipPackets.supported(player)) {
                Platform.get().sendToPlayer(player, state);
            }
        }
    }

    static void accept(State state) {
        client = state;
    }

    static void purchase(ServerPlayer player, int index) {
        String id = index >= 0 && index < FriendshipRules.NODES.size()
            ? FriendshipRules.NODES.get(index) : null;
        SkillSync.purchaseBranch(player, FriendshipRules.BRANCH, id, FriendshipNetwork::broadcast,
            () -> refresh(player, true));
    }
}
