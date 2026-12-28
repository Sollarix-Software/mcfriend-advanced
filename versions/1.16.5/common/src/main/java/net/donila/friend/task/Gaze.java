/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;
import net.donila.friend.shim.Heads;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityPose;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Gaze extends GazeRules {
    static double angle(double dz, double dx) { return MathHelper.atan2(dz, dx); }
    static float wrap(float yaw) { return MathHelper.wrapDegrees(yaw); }

    private Gaze() {
    }

    public static double asideTo(MobEntity who, Vec3d point) {
        return aside(point.x - who.getX(), point.z - who.getZ(), who.getHeadYaw());
    }

    public static void eye3(BoryaEntity who, Vec3d point) {
        trackPoint(who.eyes().point(), point, (past, goal) -> past.squaredDistanceTo(goal),
                target -> who.eyes().look2(target, false));
    }

    public static Vec3d inBoundPupil(BoryaEntity who, Vec3d point) {
        Vec3d eye = ErrandWorld.eyes(who);
        return pupil(point, point.x, point.y, point.z, eye.x, eye.z, who.getHeadYaw(), who.eyes().movePupil(), Vec3d::new);
    }

    public static void eye3(BoryaEntity who, Entity who2) {
        trackEntity(who.eyes().who2(), who2, target -> who.eyes().look2(target));
    }

    public static void release2(BoryaEntity who, Object whereTo) {
        Vec3d eye = who.eyes().point();
        release(who, whereTo, whereTo instanceof Vec3d && eye != null
            ? eye.squaredDistanceTo((Vec3d)whereTo) : Double.POSITIVE_INFINITY);
    }

    public static void at(MobEntity who, Vec3d point) {
        face(who, who.getPose() == EntityPose.SLEEPING,
                () -> who.getLookControl().lookAt(point.x, point.y, point.z),
                point.x - who.getX(), point.z - who.getZ(), who.bodyYaw, Heads.maxHeadRotation(who), angle -> {
            who.setBodyYaw((float)angle);
            who.yaw = (float)angle;
        });
    }
}

