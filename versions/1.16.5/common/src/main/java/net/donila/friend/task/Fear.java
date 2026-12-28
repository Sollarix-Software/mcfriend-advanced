package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.donila.friend.task.Threat;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

public final class Fear extends FrightReaction {
    static final class Target {
        Entity frightWhomGen, fearN, nearby;
        PlayerEntity player;
        BlockPos cell;
    }

    static PlayerEntity player(BoryaEntity who) {
        return who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 64.0, entity -> EntityPredicates.EXCEPT_SPECTATOR.test(entity) && entity.isAlive());
    }

    static boolean stepBack(BoryaEntity who, Entity he) {
        if (!retreat(who, he.getX(), he.getZ())) return false;
        who.eyes().look2(he);
        return true;
    }

    static boolean stepBack(BoryaEntity who, Vec3d point) {
        if (!retreat(who, point.x, point.z)) return false;
        who.eyes().look2(point, false);
        return true;
    }

    static boolean faceSkinToward(BoryaEntity who, Entity he, BlockPos whereTo) {
        if (!advanceFacing(who, he.getX() - who.getX(), he.getZ() - who.getZ(),
                whereTo.getX() + 0.5 - who.getX(), whereTo.getZ() + 0.5 - who.getZ())) return false;
        who.eyes().look2(he);
        return true;
    }

    static void body(BoryaEntity who, Entity he) {
        faceThreat(who, he.getX(), he.getZ());
    }

    static boolean clear(BoryaEntity who, double dx, double dz) {
        return evenly(who, new BlockPos(who.getX() + dx, who.getY(), who.getZ() + dz));
    }

    static float turn(BoryaEntity who, double dx, double dz) {
        float angle = (float)(MathHelper.atan2(dz, dx) * 57.2957763671875) - 90.0F;
        who.yaw = angle;
        who.setBodyYaw(angle);
        return angle;
    }

    static float sin(float angle) { return MathHelper.sin(angle); }
    static float cos(float angle) { return MathHelper.cos(angle); }
    static void strafe(BoryaEntity who, float speed) { who.getMoveControl().strafeTo(speed, 0.0F); }

    static void backInJump(BoryaEntity who, Entity he, BlockPos feet) {
        jumpAway(who, he.getX(), he.getZ(),
            (x, z) -> evenly(who, feet, new BlockPos(x, feet.getY(), z)),
            (x, z) -> who.setVelocity(x, who.getVelocity().y, z));
    }

    private static boolean evenly(BoryaEntity who, BlockPos cell) {
        return Fear.evenly(who, who.getBlockPos(), cell);
    }

    private static boolean evenly(BoryaEntity who, BlockPos feet, BlockPos cell) {
        BlockState here = ErrandWorld.level(who).getBlockState(feet);
        BlockState there = ErrandWorld.level(who).getBlockState(cell);
        return levelGround(Terrain.wet(there), Terrain.climbable(there),
            () -> Terrain.standable(ErrandWorld.level(who), cell, who.getHeight(), there),
            feet.getY(), cell.getY(), () -> Terrain.footHeight(ErrandWorld.level(who), cell, there)
                - Terrain.footHeight(ErrandWorld.level(who), feet, here));
    }

    static Entity fearN(BoryaEntity who, double radius) {
        List<MobEntity> nearby = who.getEntityWorld().getEntitiesByClass(MobEntity.class, who.getBoundingBox().expand(radius), who2 -> who2.isAlive() && Lines.afraid((Entity)who2) && !Threat.threat((Entity)who2));
        return closest(nearby, radius, mob -> mob.squaredDistanceTo(who));
    }
}
