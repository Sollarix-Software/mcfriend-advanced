package net.donila.friend.task;
import net.donila.friend.shim.Vecs;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

final class Survey extends SurveyPattern<Vec3d> {
    private BlockPos searchWhere;

    boolean night(BoryaEntity who) { return who.getEntityWorld().isNight(); }
    boolean moved(BoryaEntity who) { return searchWhere == null || ErrandWorld.block(who).getManhattanDistance(searchWhere) > 2; }
    List<Sights.Notable> scanArea(BoryaEntity who) {
        searchWhere = ErrandWorld.block(who);
        return Sights.landmark2(who.getEntityWorld(), who, RADIUS, HEIGHT, IdleWorld.random(who));
    }

    float wrap(float angle) { return MathHelper.wrapDegrees(angle); }
    float headYaw(BoryaEntity who) { return who.getHeadYaw(); }

    Vec3d offset(BoryaEntity who, double dx, double dy, double dz) {
        return ErrandWorld.position(who).add(dx, dy, dz);
    }

    Vec3d view(BoryaEntity who, float tilt, float turns, double distance) {
        return new Vec3d(who.getX(), who.getEyeY(), who.getZ()).add(Vecs.fromPolar(tilt, turns).multiply(distance));
    }

    Vec3d landmarkPoint(Sights.Notable mark, double height) {
        BlockPos pos = mark.where();
        return new Vec3d(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5);
    }

    double range(BoryaEntity who, Sights.Notable mark) {
        return Math.sqrt(mark.where().getSquaredDistance(new BlockPos(who.getX(), who.getEyeY(), who.getZ())));
    }
    boolean clearAbove(BoryaEntity who, Sights.Notable mark) {
        return who.getEntityWorld().getFluidState(mark.where().up()).isEmpty();
    }
    boolean open(BoryaEntity who, float tilt, float turns) {
        return Sights.opens(who, Vecs.fromPolar(tilt, turns), OPENS);
    }
    double opens(BoryaEntity who, float turns) {
        return Sights.opensOnPrep(who, Vecs.fromPolar(0.0F, turns), OPENS);
    }
    double gazeError(BoryaEntity who) { return Gaze.asideTo(who, point); }
    void look(BoryaEntity who, Vec3d target, boolean direct) {
        if (direct) who.eyes().look(target);
        else who.eyes().look2(target, false);
    }
}
