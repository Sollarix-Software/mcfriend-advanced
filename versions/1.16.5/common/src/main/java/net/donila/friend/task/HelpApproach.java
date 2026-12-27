package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

/** A failed household errand must release navigation to other tasks. */
final class HelpApproach {
    private int retryAt;
    private int deadline;
    private int progressBy;
    private int nextPath;
    private double best;

    boolean ready(BoryaEntity who) {
        return who.age >= retryAt;
    }

    void begin(BoryaEntity who) {
        deadline = who.age + 200;
        progressBy = who.age + 60;
        nextPath = who.age;
        best = Double.POSITIVE_INFINITY;
    }

    boolean advance(BoryaEntity who, double x, double y, double z, double speed) {
        int now = who.age;
        double distance = who.squaredDistanceTo(x, y, z);
        if (distance + 0.25 < best) {
            best = distance;
            progressBy = now + 60;
        }
        if (now >= deadline || now >= progressBy) {
            who.getNavigation().stop();
            retryAt = now + 200;
            return false;
        }
        if (now >= nextPath) {
            who.getNavigation().startMovingTo(x, y, z, speed);
            nextPath = now + 10;
        }
        return true;
    }
}
