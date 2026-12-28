package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

/** A single timed approach for both rescue backends. The rescue timer belongs to the owner. */
final class LootGuard extends LootAccess implements Task {
    private final HelpApproach approach = new HelpApproach();
    private boolean walking;

    @Override public String name() { return "Охрана лута"; }
    @Override public int rank() { return 54; }

    @Override public boolean claims(BoryaEntity who) {
        if (who.inFaint() || who.perished() || who.isSleeping() || !approach.ready(who) || !allowed(who)) return false;
        target = death(who);
        return target != null;
    }

    @Override public void begin(BoryaEntity who) { walking = false; }

    static boolean inReach(double squaredDistance) { return squaredDistance <= 9.0; }

    @Override public void tick(BoryaEntity who) {
        if (done(who)) {
            end(who);
            return;
        }
        double x = target.getX() + 0.5;
        double y = target.getY();
        double z = target.getZ() + 0.5;
        if (inReach(HelpMovement.distance(who, x, y, z))) {
            stopWalking(who);
            guard(who);
            return;
        }
        if (!walking) {
            approach.begin(who);
            walking = true;
        }
        if (!approach.advance(who, x, y, z, 1.15)) {
            walking = false;
            target = null;
        }
    }

    private void stopWalking(BoryaEntity who) {
        if (walking) who.getNavigation().stop();
        walking = false;
    }

    @Override public void end(BoryaEntity who) {
        stopWalking(who);
        target = null;
    }

    @Override public boolean done(BoryaEntity who) {
        return target == null || who.inFaint() || who.perished() || who.isSleeping() || !target.equals(death(who));
    }
}
