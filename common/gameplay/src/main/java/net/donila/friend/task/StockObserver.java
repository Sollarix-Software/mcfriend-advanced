package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

/** A search stays valid until the nearest player changes or moves over one block. */
final class StockObserver extends WoodStock.Observation {
    long since;

    void observe(BoryaEntity who, double range, long now) {
        locate(who, range);
        if (nearest == null || nearest.isSpectator()) {
            player = null;
            where = null;
        } else if (nearest != player || where == null || ErrandWorld.position(nearest).distanceTo(where) > 1.0) {
            player = nearest;
            where = ErrandWorld.position(player);
            since = now;
        }
    }

    boolean canReach(BoryaEntity who, double range) {
        return player != null && who.distanceTo(player) <= range;
    }

    boolean searched() { return empty == where; }
    void markEmpty() { empty = where; }
}
