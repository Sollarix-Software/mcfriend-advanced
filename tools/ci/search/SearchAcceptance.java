package net.donila.friend.glow;

import java.util.*;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.MinecraftServer;

final class TrackPayload {
    static final int PASSIVE = 0, SEARCH_ON = 1, SEARCH_OFF = 2, SEARCH_FOUND = 3, POS = 4;
    final int action;
    final boolean valid;
    TrackPayload(int action) { this(action, 0, 0, 0, false); }
    TrackPayload(int action, double x, double y, double z, boolean valid) {
        this.action = action;
        this.valid = valid;
    }
}

final class BoryaQuips {
    static void glow(SearchPlayer player, BoryaEntity who) {}
    static void found(BoryaEntity who) {}
    static void forget(UUID id) {}
    static void clear() {}
}

final class SearchPlayer {
    static final Map<UUID, SearchPlayer> online = new HashMap<>();
    final UUID uuid = UUID.randomUUID();
    BoryaEntity target = new BoryaEntity();
    boolean visible = true;
    final List<TrackPayload> received = new ArrayList<>();
    SearchPlayer() { online.put(uuid, this); }
    UUID id() { return uuid; }
    static int ticks(MinecraftServer server) { return server.tick; }
    static UUID id(BoryaEntity who) { return who.id; }
    static SearchPlayer find(MinecraftServer server, UUID id) { return online.get(id); }
    BoryaEntity target() { return target; }
    boolean spotted(BoryaEntity who, double range) { return visible && who == target && range == 8; }
    void send(TrackPayload packet) { received.add(packet); }
    void tell(String text) {}
    TrackPayload last() { return received.get(received.size() - 1); }
}

public final class SearchAcceptance {
    private static void check(boolean value, String test) {
        if (!value) throw new AssertionError(test);
    }

    private static void advance(MinecraftServer server, int ticks) {
        for (int i = 0; i < ticks; i++) {
            server.tick++;
            ActiveSearch.tick(server);
        }
    }

    public static void main(String[] args) {
        MinecraftServer server = new MinecraftServer();
        SearchPlayer a = new SearchPlayer(), b = new SearchPlayer();
        check(!ActiveSearch.choose(a, "unknown") && a.received.isEmpty(), "unknown action");
        ActiveSearch.choose(a, "актив");
        ActiveSearch.choose(b, "пассив");
        check(ActiveSearch.tracks(a.target.id) && !ActiveSearch.tracks(b.target.id), "isolated glow");
        check(b.last().valid, "initial position");
        advance(server, 49);
        a.visible = false;
        advance(server, 1);
        a.visible = true;
        advance(server, 49);
        check(ActiveSearch.tracks(a.target.id), "requires uninterrupted sight");
        UUID previous = a.target.id;
        a.target = new BoryaEntity();
        b.target = null;
        advance(server, 1);
        check(!b.last().valid && !ActiveSearch.tracks(previous), "lost target");
        advance(server, 48);
        check(ActiveSearch.tracks(a.target.id), "new target has its own counter");
        advance(server, 1);
        check(!ActiveSearch.tracks(a.target.id) && a.last().action == TrackPayload.SEARCH_FOUND, "found");
        ActiveSearch.choose(a, "актив");
        ActiveSearch.choose(a, "актив");
        check(a.last().action == TrackPayload.SEARCH_OFF && !ActiveSearch.tracks(a.target.id), "stop");
        ActiveSearch.disconnect(b.id());
        int count = b.received.size();
        advance(server, 10);
        check(count == b.received.size(), "disconnect");
        ActiveSearch.choose(a, "актив");
        ActiveSearch.clear();
        check(!ActiveSearch.tracks(a.target.id), "world closed");
        check(Locator.inView(0, 0, -1, 179, 0) && !Locator.inView(0, 0, -1, 0, 0), "yaw wrap");
        check(!Locator.inView(0, 10, 1, 0, 0), "pitch");
        check(Locator.dot(127) == 0 && Locator.dot(128) == 1 && Locator.dot(196) == 2
            && Locator.dot(332) == 3 && Locator.markerX(321, 0) == 156, "pointer");
        System.out.println("CI_ACTIVE_SEARCH_OK");
    }
}
