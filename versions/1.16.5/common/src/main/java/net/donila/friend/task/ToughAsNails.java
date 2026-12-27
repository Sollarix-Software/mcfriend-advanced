package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.FriendModule;
import net.donila.friend.module.FriendModules;
import net.donila.friend.module.ToughAsNailsAccess;
import net.minecraft.entity.player.PlayerEntity;

public final class ToughAsNails implements FriendModule {
    private static final String ID = "toughasnails";
    private static final long REMINDER = 20 * 90L;
    private final ToughAsNailsAccess api = new ToughAsNailsAccess();
    private final Map<BoryaEntity, Map<UUID, Long>> recent = new WeakHashMap<>();

    public static void register() {
        FriendModules.register(ID, ID, ToughAsNails::new);
    }

    @Override public String id() { return ID; }

    @Override
    public void serverStarted() {
        recent.clear();
        api.bind(false);
    }

    @Override
    public void tick(BoryaEntity who) {
        if (who.age % 40 != 0 || !who.isAlive() || who.perished() || who.isSleeping()
                || who.inFaint() || who.bubble().say() || who.enemy().alert()) return;

        long now = who.getEntityWorld().getTime();
        Map<UUID, Long> reminders = recent.computeIfAbsent(who, ignored -> new HashMap<>());
        reminders.values().removeIf(until -> until <= now);
        PlayerEntity player = recipient(who, reminders);
        if (player == null) return;

        if (api.thirsty(player) && who.answer2(McFriend.id("tan_player_thirst"), player)) reminders.put(player.getUuid(), now + REMINDER);
    }

    static PlayerEntity recipient(BoryaEntity who, Map<UUID, Long> reminders) {
        PlayerEntity nearest = null;
        double best = 8.0 * 8.0;
        for (PlayerEntity candidate : who.getEntityWorld().getPlayers()) {
            double distance = who.squaredDistanceTo(candidate);
            if (distance > best || !candidate.isAlive() || candidate.isSpectator() || candidate.isCreative()) continue;
            if (reminders.containsKey(candidate.getUuid()) || who.refusesHelp(candidate)) continue;
            best = distance;
            nearest = candidate;
        }
        return nearest;
    }
}
