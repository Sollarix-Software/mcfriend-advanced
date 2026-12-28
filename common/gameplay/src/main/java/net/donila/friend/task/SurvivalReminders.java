package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModule;
import net.donila.friend.module.ToughAsNailsAccess;

/** Choose a nearby eligible player and avoid repeating survival advice to that player. */
public abstract class SurvivalReminders<P> implements FriendModule {
    static final String ID = "toughasnails";
    private static final long REMINDER = 20 * 90L;
    private final Map<BoryaEntity, Map<UUID, Long>> recent = new WeakHashMap<>();
    private final ToughAsNailsAccess api = new ToughAsNailsAccess();

    abstract boolean supportsTemperature();
    abstract Iterable<? extends P> players(BoryaEntity who);
    abstract double distance(BoryaEntity who, P player);
    abstract UUID idOf(P player);
    abstract boolean eligible(BoryaEntity who, P player);
    abstract String temperature(ToughAsNailsAccess access, BoryaEntity who, P player);
    abstract boolean tell(BoryaEntity who, P player, String line);

    @Override public final String id() { return ID; }

    @Override public final void serverStarted() {
        recent.clear();
        api.bind(supportsTemperature());
    }

    @Override public final void tick(BoryaEntity who) {
        if (ErrandWorld.age(who) % 40 != 0 || !who.isAlive() || who.perished() || who.isSleeping()
                || who.inFaint() || who.bubble().say() || who.enemy().alert()) return;
        long now = ErrandWorld.time(who);
        Map<UUID, Long> reminders = recent.computeIfAbsent(who, ignored -> new HashMap<>());
        reminders.values().removeIf(until -> until <= now);
        P player = nearest(who, reminders);
        if (player == null) return;
        String line = temperature(api, who, player);
        if ((line.isEmpty() || line.startsWith("tan_ambient_")) && api.thirsty(player)) line = "tan_player_thirst";
        if (!line.isEmpty() && tell(who, player, line)) reminders.put(idOf(player), now + REMINDER);
    }

    final P nearest(BoryaEntity who, Map<UUID, Long> reminders) {
        P nearest = null;
        double best = 8.0 * 8.0;
        for (P candidate : players(who)) {
            double distance = distance(who, candidate);
            if (distance > best || reminders.containsKey(idOf(candidate)) || !eligible(who, candidate)) continue;
            best = distance;
            nearest = candidate;
        }
        return nearest;
    }
}
