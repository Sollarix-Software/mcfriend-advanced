package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

public final class Gaze extends GazeRules {
    static double angle(double dz, double dx) { return Mth.atan2(dz, dx); }
    static float wrap(float yaw) { return Mth.wrapDegrees(yaw); }

    private Gaze() {
    }

    public static double asideTo(Mob who, Vec3 point) {
        return aside(point.x - who.getX(), point.z - who.getZ(), who.getYHeadRot());
    }

    public static void eye3(BoryaEntity who, Vec3 point) {
        trackPoint(who.eyes().point(), point, (past, goal) -> past.distanceToSqr(goal),
                target -> who.eyes().look2(target, false));
    }

    public static Vec3 inBoundPupil(BoryaEntity who, Vec3 point) {
        Vec3 eye = ErrandWorld.eyes(who);
        return pupil(point, point.x, point.y, point.z, eye.x, eye.z, who.getYHeadRot(), who.eyes().movePupil(), Vec3::new);
    }

    public static void eye3(BoryaEntity who, Entity who2) {
        trackEntity(who.eyes().who2(), who2, target -> who.eyes().look2(target));
    }

    public static void release2(BoryaEntity who, Object whereTo) {
        Vec3 eye = who.eyes().point();
        release(who, whereTo, whereTo instanceof Vec3 && eye != null
            ? eye.distanceToSqr((Vec3)whereTo) : Double.POSITIVE_INFINITY);
    }

    public static void at(Mob who, Vec3 point) {
        face(who, who.hasPose(Pose.SLEEPING),
                () -> who.getLookControl().setLookAt(point.x, point.y, point.z),
                point.x - who.getX(), point.z - who.getZ(), who.yBodyRot, who.getMaxHeadYRot(), angle -> {
            who.setYBodyRot((float)angle);
            who.setYRot((float)angle);
        });
    }
}
