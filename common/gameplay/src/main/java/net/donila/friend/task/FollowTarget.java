package net.donila.friend.task;

import java.util.UUID;
import java.util.function.Predicate;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

/** A player can stand on a different block from the one containing their feet. */
abstract class FollowTarget<P, D> implements Task {
    private P previousPillar;

    abstract P feet();
    abstract P footing(BoryaEntity who);
    abstract double footHeight(BoryaEntity who, P at);
    abstract double playerY();
    abstract boolean inFlight();
    abstract boolean supported();
    abstract P shift(P at, int height);
    abstract int y(P at);
    abstract Iterable<D> sides();
    abstract P beside(P at, D direction);
    abstract boolean water(BoryaEntity who, P at);
    abstract boolean clear(BoryaEntity who, P at);
    abstract double distance(BoryaEntity who, P at);
    abstract String label(P at);

    static boolean eligible(BoryaEntity who, UUID id, boolean allowed, boolean spectator, boolean alive) {
        return allowed && !spectator && alive && who.otherWorld().canFollow(id) && !who.keepsDistance(id)
            && (!who.switched("ходить за мной") || net.donila.friend.entity.SharedAccess.orders(who, id));
    }

    static boolean closeDigging(double distance) {
        return distance <= 8.0;
    }

    final P waterAboveByYou(BoryaEntity who) {
        P at = feet();
        if (!water(who, at)) {
            at = shift(at, -1);
            if (!water(who, at)) return null;
        }
        P above = shift(at, 1);
        while (water(who, above)) {
            at = above;
            above = shift(at, 1);
        }
        return at;
    }

    final P youStands(BoryaEntity who) {
        return supported() || inFlight() ? feet() : footing(who);
    }

    final P pillarTowardYou(BoryaEntity who) {
        if (!who.existsThanBuilding() || inFlight()) return null;
        P at = youStands(who);
        P best = null;
        double nearest = Double.MAX_VALUE;
        int height = (int)Math.ceil(ErrandWorld.height(who));
        for (D direction : sides()) {
            P candidate = beside(at, direction);
            int i = 0;
            while (i < height && clear(who, shift(candidate, i))) ++i;
            if (i < height) continue;
            double d = distance(who, candidate);
            if (d < nearest) {
                nearest = d;
                best = candidate;
            }
        }
        if (best != null && !best.equals(previousPillar)) {
            McFriend.LOGGER.info("Боря: места у тебя нет — строю столб к тебе, в {}", label(best));
        }
        previousPillar = best;
        return best;
    }

    final Predicate<P> levelWith(BoryaEntity who) {
        if (!who.existsThanBuilding() || inFlight()) return point -> true;
        P at = youStands(who);
        double height = at.equals(feet()) ? playerY() : footHeight(who, at);
        return point -> y(point) > height - 1.0;
    }
}
