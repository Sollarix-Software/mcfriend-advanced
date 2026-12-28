package net.donila.friend.entity;

/** Coordinates vanilla movement, deliberate strafing and the companion's jump controller. */
final class SteeringCycle {
    private SteeringCycle() {}

    static void tick(Steering steering) {
        if (steering.jumping() && steering.afloat()) steering.waitHere();
        Hop hop = steering.hop();
        boolean ours = hop != null && hop.pressed();
        boolean moving = steering.moving();
        boolean aside = steering.strafing();
        if (aside && steering.ownMove) {
            steering.applyStrafe();
            steering.waitHere();
        } else {
            steering.vanillaTick();
        }
        steering.ownMove = false;
        if (!aside) steering.clearStrafe();
        if (hop != null && moving && !ours && steering.jumping() && steering.needless()) {
            hop.release();
            steering.resume();
        }
    }
}
