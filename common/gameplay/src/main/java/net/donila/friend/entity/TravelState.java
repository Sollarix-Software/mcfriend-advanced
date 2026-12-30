package net.donila.friend.entity;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.task.AtEntrance;
import net.donila.friend.task.Fight;
import net.donila.friend.task.Foe;
import net.donila.friend.task.NothingToDo;
import net.donila.friend.task.Task;

/** Tracking the travelling player, respecting long trips on foot and exhausting route retries. */
final class TravelState {
    private static final double REJOIN = 60.0;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final int[] HEIGHTS = {0, 1, -1, -2, -3};

    private TravelState() {}

    static void afterDeathsCheck(BoryaEntity who) {
        if (!who.serverSide()) return;
        BoryaEntity.Traveler traveler = who.traveler();
        if (traveler == null) return;
        int deaths = traveler.deaths();
        if (deaths < 0) return;
        double distance = who.distanceTo(traveler.player);
        if (who.yourDeaths >= 0 && deaths > who.yourDeaths && distance > REJOIN) {
            who.onFootAfterDeaths = true;
            who.wasNearby = false;
            McFriend.LOGGER.info("Боря: ты умер — иду к тебе пешком до {} бл (ты в {} бл)", (int)REJOIN, (int)distance);
        }
        who.yourDeaths = deaths;
        if (who.onFootAfterDeaths && distance <= REJOIN) {
            who.onFootAfterDeaths = false;
            McFriend.LOGGER.info("Боря: дошёл до тебя после твоей смерти (в {} бл) — телепорт снова можно", (int)distance);
        }
    }

    private static boolean following(BoryaEntity who) {
        return who.switched("ходить за мной") || who.firewood != null && who.firewood.behindMe
            || who.foundFood != null && who.foundFoodBehindMe;
    }

    static void nearbyCheck(BoryaEntity who) {
        Task current = who.tasks().current();
        boolean free = !who.ordered() && (current == null || current instanceof NothingToDo
            || current instanceof AtEntrance || "ходить за мной".equals(current.name()));
        if (free) {
            if (!who.wasNearby && who.nearbyOwner(REJOIN) != null) {
                who.wasNearby = true;
                McFriend.LOGGER.info("Боря: рядом с тобой — отстану, догоню телепортом");
            }
        } else if (who.wasNearby && !following(who) && !(current instanceof Fight) && !(current instanceof Foe)) {
            who.wasNearby = false;
        }
    }

    static boolean lockFollow(boolean locked, double player, double companion) {
        return locked ? player > 32.0 || companion > 32.0 : player > 100.0 && companion > 100.0;
    }

    static void behindMeFarCheck(BoryaEntity who) {
        if (!who.serverSide()) return;
        HomeMemory.Home home = who.home().home();
        BoryaEntity.Traveler traveler = who.traveler();
        if (home == null || !following(who) || traveler == null) {
            if (who.behindMeFar) McFriend.LOGGER.info("Боря: кнопка «Иди за мной» далеко от дома больше не заперта");
            who.behindMeFar = false;
            return;
        }
        double player = Math.hypot(traveler.player.getX() - home.x(), traveler.player.getZ() - home.z());
        double companion = Math.hypot(who.getX() - home.x(), who.getZ() - home.z());
        boolean locked = lockFollow(who.behindMeFar, player, companion);
        if (locked == who.behindMeFar) return;
        who.behindMeFar = locked;
        if (locked) {
            McFriend.LOGGER.info("Боря: мы далеко от дома (ты в {} бл, я в {} бл) — «Иди за мной» заперта до возвращения", (int)player, (int)companion);
        } else {
            McFriend.LOGGER.info("Боря: мы оба у дома — «Иди за мной» снова можно выключить");
        }
    }

    static void youWasWritten(BoryaEntity who) {
        BoryaEntity.Traveler traveler = who.traveler();
        if (traveler == null) {
            who.youWas.clear();
            who.youWasWho = null;
            return;
        }
        if (!traveler.id().equals(who.youWasWho)) {
            who.youWas.clear();
            who.youWasWho = traveler.id();
        }
        who.youWas.addLast(traveler.position());
        while (who.youWas.size() > 6) who.youWas.removeFirst();
    }

    static boolean youStopped(BoryaEntity who) {
        return who.youWas.size() >= 6 && Math.hypot(who.youWas.getLast().x - who.youWas.getFirst().x,
            who.youWas.getLast().z - who.youWas.getFirst().z) < 10.0;
    }

    static void recordCrumb(BoryaEntity who) {
        if (who.crumbWorld != who.travelDimension()) {
            if (who.crumbWorld != null) LivingSocial.record(who, SharedAccess.owner(who), "travel", "");
            who.crumbWorld = who.travelDimension();
            who.pathCrumbs.clear();
        }
        if (who.pathCrumbs.isEmpty() || who.crumbDistance() >= 16.0) {
            who.pathCrumbs.addLast(who.crumb());
            while (who.pathCrumbs.size() > BoryaEntity.MAX_CRUMBS) who.pathCrumbs.pollFirst();
        }
    }

    interface Space<P> {
        boolean loaded(P pos, int x, int z);
        P footing(P pos, int x, int y, int z);
    }

    static <P> boolean trapped(P start, Space<P> space) {
        ArrayDeque<P> queue = new ArrayDeque<>();
        Set<P> seen = new HashSet<>();
        queue.add(start);
        seen.add(start);
        while (!queue.isEmpty()) {
            P here = queue.removeFirst();
            for (int[] side : SIDES) {
                if (!space.loaded(here, side[0], side[1])) return false;
                for (int dy : HEIGHTS) {
                    P next = space.footing(here, side[0], dy, side[1]);
                    if (next == null) continue;
                    if (seen.add(next)) {
                        if (seen.size() >= 64) return false;
                        queue.add(next);
                    }
                    break;
                }
            }
        }
        return true;
    }

    static boolean afterLast(BoryaEntity who) {
        if (!who.underOneself) {
            return false;
        }

        who.underOneself = false;
        if (!who.usuallyEmpty() && !who.longAgoNotNearest()) {
            if (who.usuallyExhausted()) {
                who.circleWithoutSense = who.nearestTick() == who.circleNearestTick ? who.circleWithoutSense + 1 : 1;
                who.circleNearestTick = who.nearestTick();
                if (who.circleWithoutSense >= 2) {
                    who.circleWithoutSense = 0;
                    McFriend.LOGGER.info("Боря: поиск обшарил всё, дороги нет и с копанием, второй круг подряд — сдаюсь сразу");
                    return false;
                }
            } else {
                who.circleWithoutSense = 0;
            }

            McFriend.LOGGER.info("Боря: последняя попытка пути до цели не дала — снова обычный поиск");
            return true;
        } else {
            return false;
        }
    }
}
