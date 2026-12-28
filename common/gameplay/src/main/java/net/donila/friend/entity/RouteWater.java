package net.donila.friend.entity;

import net.donila.friend.platform.PositionText;

import java.util.Collections;
import java.util.Set;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.move.Danger;
import net.donila.friend.move.Escape;
import net.donila.friend.move.Flood;
import net.donila.friend.move.Hazard;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Snapshot;
import net.donila.friend.move.Terrain;

/** Shore search, failed jumps, and air pockets seen along the current path. */
final class RouteWater {
    private RouteWater() {}

    static boolean avoid(WalkerEntity who) {
        if (!who.inWater()) {
            who.refreshFlood();
            return who.flood.flowing() && who.flood.body(who.walkCell()) <= 1
                && who.flee(who.flood, 3, "рядом разливается вода");
        }
        long now = who.motionTime();
        if (who.swimAlongDoes() || now < who.shoreSearchIn) return false;
        Hazard water = Flood.wet(who.walkWorld());
        Danger danger = who.angryNearby();
        Hazard safe = danger.exists() ? who.safeShore(water, danger) : water;
        Snapshot snapshot = Snapshot.around(who.walkWorld(), who.walkCell(), 42);
        Set<Router.Leap> banned = Moves.WATER_REPAIRS ? who.banned() : Collections.emptySet();
        Route shore = Escape.find(snapshot, who.walkCell(), who.body(), safe, 1, 40, 6000, banned);
        if (shore.moves().isEmpty() && danger.exists()) {
            shore = Escape.find(snapshot, who.walkCell(), who.body(), water, 1, 40, 6000, banned);
        }
        boolean found = who.flee(shore, "в воде — выбираюсь на сушу");
        if (!found) who.shoreSearchIn = now + 20L;
        return found;
    }

    static int shoreBody(int water, double distance) {
        return water >= 1 && distance >= 8.0 ? 1 : 0;
    }

    static void afloat(WalkerEntity who, Move move) {
        if (who.reached(who.route.target(who.step))) {
            who.step++;
            who.stuck = 0;
            if (who.step >= who.route.size()) who.arrived();
        } else if (who.getY() < Terrain.footHeight(who.walkWorld(), move.from()) - 0.5) {
            fail(who, move, "сорвался в воду перед прыжком");
        } else if (move.kind() == Move.Kind.DROP) {
            WalkerSafety.drive(who, move);
        } else if (++who.stuck > 40) {
            fail(who, move, "прыжок из воды");
        }
    }

    private static void fail(WalkerEntity who, Move move, String reason) {
        McFriend.LOGGER.info("{}Ходок: {}, пересчитываю путь к {}", who.label(), reason, PositionText.format(move.to()));
        who.blame(move, reason);
        who.carryOn(reason);
    }

    static boolean springyUp(WalkerEntity who) {
        if (!who.headWet() || who.getY() > who.surfacedY + 0.3) {
            who.surfacedY = who.getY();
            who.surfacedTick = 0;
            return false;
        }
        if (++who.surfacedTick <= 20) return false;
        McFriend.LOGGER.info("{}Ходок: не могу всплыть, ищу дно (осталось воздуха {})", who.label(), who.airLeft());
        who.upCloses = who.motionTime() + 200L;
        who.toFull = false;
        who.surfacedTick = 0;
        return true;
    }

    static boolean deeper(WalkerEntity who, int height) {
        if (who.route.isEmpty() || who.step >= who.route.size()) {
            return who.goal != null && who.goal.getY() < height;
        }
        int last = Math.min(who.route.size(), who.step + 40);
        for (int i = who.step; i < last; i++) {
            Move move = who.route.move(i);
            if (move.to().getY() < height) return true;
            if (who.breather(move)) return false;
        }
        return false;
    }

    static int moveToBreather(WalkerEntity who) {
        int last = Math.min(who.route.size(), who.step + 40);
        for (int i = who.step; i < last; i++) {
            if (who.breather(who.route.move(i))) return i - who.step + 1;
        }
        return -1;
    }

    static <P> int bottom(IntFunction<P> below, Predicate<P> door, Predicate<P> solid) {
        for (int i = 0; i <= 64; i++) {
            P cell = below.apply(i);
            if (door.test(cell)) return i;
            if (solid.test(cell)) break;
        }
        return -1;
    }

    static <P> int surface(IntFunction<P> above, Predicate<P> dry, Predicate<P> clear) {
        for (int i = 0; i < 64; i++) {
            P cell = above.apply(1 + i);
            if (dry.test(cell)) return clear.test(cell) ? i : -1;
        }
        return -1;
    }
}
