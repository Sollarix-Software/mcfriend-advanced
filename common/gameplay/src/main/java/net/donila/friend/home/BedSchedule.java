package net.donila.friend.home;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Sleep;

import java.util.UUID;
import java.util.Map;
import java.util.HashMap;
import java.util.Arrays;
import java.util.function.Function;
import java.util.function.BiPredicate;
import java.util.function.Consumer;

/** World-wide sleep gate and deduplicated bed snapshots. */
public abstract class BedSchedule {
    static final int LABEL_EVERY = 20;
    public static final String GO = "mcfriend.sleep.borya_going";
    public static final String FALLS_ASLEEP = "mcfriend.sleep.borya_falling_asleep";
    public static final String ANGRY = "mcfriend.sleep.borya_angry";
    public static final String NOT_FOUND = "mcfriend.sleep.borya_no_bed";
    public static volatile String label2;
    public static volatile long labelWhen = -1L;

    private static final Map<UUID, long[]> SENT = new HashMap<>();

    static <W,U> void sync(int ticks, Iterable<W> worlds, Function<W,List<U>> viewers,
            Function<W,long[]> beds, Function<U,UUID> id, BiPredicate<U,long[]> send) {
        if (ticks % 20 != 0) return;
        for (W world : worlds) {
            List<U> players = viewers.apply(world);
            if (players.isEmpty()) continue;
            long[] snapshot = beds.apply(world);
            for (U player : players) {
                UUID key = id.apply(player);
                if (!Arrays.equals(SENT.get(key), snapshot) && send.test(player, snapshot)) SENT.put(key, snapshot);
            }
        }
    }

    static void forget(UUID id) { SENT.remove(id); }

    static boolean may(List<? extends BoryaEntity> BORYA, long now, Consumer<String> message) {
        if (BORYA.isEmpty()) {
            return true;
        }

        boolean sleepAll = true;

        for (BoryaEntity borya : BORYA) {
            if (!Sleep.sleepLong(borya) && !borya.inFaint()) {
                sleepAll = false;
            }
        }

        if (sleepAll) {
            return true;
        }

        if (now % 20L == 0L) {
            boolean notFound = false;
            boolean go2 = false;
            boolean angry = false;

            for (BoryaEntity borya : BORYA) {
                if (!Sleep.sleepLong(borya) && !borya.isSleeping() && !borya.inFaint()) {
                    if (now < borya.hurtTo()) {
                        angry = true;
                    } else {
                        borya.bed().check(borya);
                        if (Sleep.goSleep(borya)) {
                            go2 = true;
                        } else {
                            notFound = true;
                        }
                    }
                }
            }

            String key = angry ? ANGRY : notFound ? NOT_FOUND : go2 ? GO : FALLS_ASLEEP;
            message.accept(key);
            label2 = key;
            labelWhen = now;
        }
        return false;
    }
}
