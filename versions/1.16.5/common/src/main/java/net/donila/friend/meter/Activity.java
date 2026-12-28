package net.donila.friend.meter;

import net.donila.friend.entity.BoryaEntity;

final class Activity {
    private Activity() {}

    static long day(BoryaEntity who) {
        return who.getEntityWorld().getTimeOfDay();
    }

    static boolean swimming(BoryaEntity who) {
        return who.isTouchingWater() && who.getVelocity().multiply(1.0, 0.0, 1.0).lengthSquared() > 1.0E-4;
    }
}
