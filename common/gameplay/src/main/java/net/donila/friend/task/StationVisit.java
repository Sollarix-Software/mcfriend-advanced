package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

/** A workbench and a furnace share a timed approach and a look at the work surface. */
abstract class StationVisit {
    static final double CLOSE = 2.0;
    static final int WILL_REACH = 1200;
    final Workshop.Station station;
    private int trip = -1;
    private long goNotEarly;
    private long willReachTo = -1L;
    private int notLeftPlace;
    int tick2;
    String whySo = "";

    StationVisit(Workshop.Station station) { this.station = station; }

    final void stop(BoryaEntity who) {
        if (trip >= 0 && who.trip() == trip) who.stop();
        trip = -1;
    }

    final boolean faced(BoryaEntity who) {
        Gaze.eye3(who, station.center);
        return ++tick2 >= 6 && (Gaze.asideTo(who, station.center) <= 15.0 || tick2 >= 30);
    }

    final boolean timedOut(BoryaEntity who) {
        return notLeftPlace >= 3 || ErrandWorld.time(who) > willReachTo;
    }

    final boolean approach(BoryaEntity who, HouseholdAccess.Area area) {
        long now = ErrandWorld.time(who);
        if (willReachTo < 0L) willReachTo = now + WILL_REACH;
        double dx = who.getX() - (station.pos.getX() + 0.5);
        double dz = who.getZ() - (station.pos.getZ() + 0.5);
        if (Math.hypot(dx, dz) <= CLOSE && Math.abs(who.getY() - station.pos.getY()) < 2.5) {
            stop(who);
            return true;
        }

        if ((trip < 0 || who.trip() != trip) && now >= goNotEarly) {
            station.whereTo = WoodenThings.whereGettingUp(area.world, who, station.pos);
            if (station.whereTo != null && ErrandWorld.send(who, station.whereTo)) trip = who.trip();
            else notLeftPlace++;
            goNotEarly = now + 20L;
        }
        return false;
    }
}
