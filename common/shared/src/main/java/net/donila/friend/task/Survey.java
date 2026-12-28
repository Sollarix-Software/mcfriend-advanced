package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class Survey extends SurveyPattern<Vec3> {
    private BlockPos searchWhere;

    boolean night(BoryaEntity who) { return who.level().isNight(); }
    boolean moved(BoryaEntity who) { return searchWhere == null || ErrandWorld.block(who).distManhattan(searchWhere) > 2; }
    List<Sights.Notable> scanArea(BoryaEntity who) {
        searchWhere = ErrandWorld.block(who);
        return Sights.landmark2(who.level(), who, RADIUS, HEIGHT, IdleWorld.random(who));
    }

    float wrap(float angle) { return Mth.wrapDegrees(angle); }
    float headYaw(BoryaEntity who) { return who.getYHeadRot(); }

    Vec3 offset(BoryaEntity who, double dx, double dy, double dz) {
        return ErrandWorld.position(who).add(dx, dy, dz);
    }

    Vec3 view(BoryaEntity who, float tilt, float turns, double distance) {
        return who.getEyePosition().add(Vec3.directionFromRotation(tilt, turns).scale(distance));
    }

    Vec3 landmarkPoint(Sights.Notable mark, double height) {
        BlockPos pos = mark.where();
        return new Vec3(pos.getX() + 0.5, pos.getY() + height, pos.getZ() + 0.5);
    }

    double range(BoryaEntity who, Sights.Notable mark) {
        return Math.sqrt(mark.where().distToCenterSqr(who.getEyePosition()));
    }
    boolean clearAbove(BoryaEntity who, Sights.Notable mark) {
        return who.level().getFluidState(mark.where().above()).isEmpty();
    }
    boolean open(BoryaEntity who, float tilt, float turns) {
        return Sights.opens(who, Vec3.directionFromRotation(tilt, turns), OPENS);
    }
    double opens(BoryaEntity who, float turns) {
        return Sights.opensOnPrep(who, Vec3.directionFromRotation(0.0F, turns), OPENS);
    }
    double gazeError(BoryaEntity who) { return Gaze.asideTo(who, point); }
    void look(BoryaEntity who, Vec3 target, boolean direct) {
        if (direct) who.eyes().look(target);
        else who.eyes().look2(target, false);
    }
}
