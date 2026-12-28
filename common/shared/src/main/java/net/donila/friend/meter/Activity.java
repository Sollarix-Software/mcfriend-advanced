package net.donila.friend.meter;

import net.donila.friend.entity.BoryaEntity;

final class Activity {
    private Activity() {}

    static long day(BoryaEntity who) {
        return who.level().getDayTime();
    }

    static boolean swimming(BoryaEntity who) {
        return who.isInWater() && who.getDeltaMovement().horizontalDistanceSqr() > 1.0E-4;
    }
}
