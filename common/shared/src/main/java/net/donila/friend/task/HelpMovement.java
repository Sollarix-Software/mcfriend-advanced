package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

final class HelpMovement {
    private HelpMovement() {}
    static int now(BoryaEntity who) { return who.tickCount; }
    static double distance(BoryaEntity who, double x, double y, double z) { return who.distanceToSqr(x, y, z); }
    static boolean move(BoryaEntity who, double x, double y, double z, double speed) { return who.getNavigation().moveTo(x, y, z, speed); }
}
