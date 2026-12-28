package net.donila.friend.glow;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.MinecraftServer;

public final class ActiveSearch {
    private static final double FOUND_DISTANCE = 8.0;
    private static final int FOUND_TICKS = 50;
    private static final Map<UUID, State> ACTIVE = new HashMap<>();
    private static final Set<UUID> PASSIVE = new HashSet<>();

    private ActiveSearch() {
    }

    public static boolean watching(UUID player) {
        return ACTIVE.containsKey(player) || PASSIVE.contains(player);
    }

    public static boolean choose(SearchPlayer player, String action) {
        if ("пассив".equals(action)) togglePassive(player);
        else if ("актив".equals(action)) toggle(player);
        else return false;
        return true;
    }

    private static void togglePassive(SearchPlayer player) {
        UUID id = player.id();
        boolean on;
        if (PASSIVE.contains(id)) {
            PASSIVE.remove(id);
            on = false;
        } else {
            PASSIVE.add(id);
            on = true;
        }
        player.send(new TrackPayload(TrackPayload.PASSIVE));
        if (on) {
            sendPos(player);
        }
    }

    private static void toggle(SearchPlayer player) {
        if (ACTIVE.containsKey(player.id())) {
            stop(player, false);
            return;
        }

        State state = new State();
        ACTIVE.put(player.id(), state);
        BoryaEntity borya = player.target();
        if (borya != null) {
            state.borya = SearchPlayer.id(borya);
            state.greeted = true;
            BoryaQuips.glow(player, borya);
        }
        player.send(new TrackPayload(TrackPayload.SEARCH_ON));
        sendPos(player);
        player.tell("Активный поиск включён");
    }

    public static void stop(SearchPlayer player, boolean found) {
        State state = ACTIVE.remove(player.id());
        if (state == null) {
            return;
        }
        player.send(new TrackPayload(found ? TrackPayload.SEARCH_FOUND : TrackPayload.SEARCH_OFF));
        player.tell(found ? "Боря найден" : "Активный поиск выключен");
    }

    public static void disconnect(UUID id) {
        PASSIVE.remove(id);
        ACTIVE.remove(id);
        BoryaQuips.forget(id);
    }

    private static void sendPos(SearchPlayer player) {
        BoryaEntity borya = player.target();
        if (borya != null) {
            player.send(new TrackPayload(TrackPayload.POS, borya.getX(), borya.getY(), borya.getZ(), true));
        } else {
            player.send(new TrackPayload(TrackPayload.POS, 0.0, 0.0, 0.0, false));
        }
    }

    public static void tick(MinecraftServer server) {
        Iterator<Map.Entry<UUID, State>> entries = ACTIVE.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<UUID, State> entry = entries.next();
            SearchPlayer player = SearchPlayer.find(server, entry.getKey());
            if (player == null) {
                entries.remove();
                continue;
            }
            State state = entry.getValue();
            if (follow(player, state)) {
                entries.remove();
                player.send(new TrackPayload(TrackPayload.SEARCH_FOUND));
                player.tell("Боря найден");
            }
        }

        if (SearchPlayer.ticks(server) % 10 == 0 && (!ACTIVE.isEmpty() || !PASSIVE.isEmpty())) {
            Set<UUID> watchers = new HashSet<>(PASSIVE);
            watchers.addAll(ACTIVE.keySet());
            for (UUID id : watchers) {
                SearchPlayer player = SearchPlayer.find(server, id);
                if (player == null) {
                    PASSIVE.remove(id);
                    continue;
                }
                sendPos(player);
            }
        }
    }

    private static boolean follow(SearchPlayer player, State state) {
        BoryaEntity borya = player.target();
        UUID next = borya == null ? null : SearchPlayer.id(borya);
        if (state.borya != null && !state.borya.equals(next)) {
            state.borya = null;
            state.seen = 0;
            state.greeted = false;
        }
        if (borya == null) {
            return false;
        }

        state.borya = next;
        if (!state.greeted) {
            state.greeted = true;
            BoryaQuips.glow(player, borya);
        }
        if (player.spotted(borya, FOUND_DISTANCE)) {
            state.seen++;
            if (state.seen >= FOUND_TICKS) {
                BoryaQuips.found(borya);
                return true;
            }
            return false;
        }
        state.seen = 0;
        return false;
    }

    public static void clear() {
        BoryaQuips.clear();
        ACTIVE.clear();
        PASSIVE.clear();
    }

    public static boolean tracks(UUID boryaId) {
        for (State state : ACTIVE.values()) {
            if (boryaId.equals(state.borya)) {
                return true;
            }
        }
        return false;
    }

    private static final class State {
        private UUID borya;
        private int seen;
        private boolean greeted;
    }
}
