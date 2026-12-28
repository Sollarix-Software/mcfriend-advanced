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
        return ready(HelpMovement.now(who));
    }

    boolean ready(int now) { return now >= retryAt; }

    void begin(BoryaEntity who) { begin(HelpMovement.now(who)); }

    void begin(int now) {
        deadline = now + 200;
        progressBy = now + 60;
        nextPath = now;
        best = Double.POSITIVE_INFINITY;
    }

    boolean stalled(int now, double distance) {
        if (distance + 0.25 < best) {
            best = distance;
            progressBy = now + 60;
        }
        if (now >= deadline || now >= progressBy) {
            retryAt = now + 200;
            return true;
        }
        return false;
    }

    boolean advance(BoryaEntity who, double x, double y, double z, double speed) {
        int now = HelpMovement.now(who);
        if (stalled(now, HelpMovement.distance(who, x, y, z))) {
            who.getNavigation().stop();
            return false;
        }
        if (now >= nextPath) {
            HelpMovement.move(who, x, y, z, speed);
            nextPath = now + 10;
        }
        return true;
    }
}
