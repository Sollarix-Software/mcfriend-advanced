package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.talk.Lines;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Fear extends FrightReaction {
    static final class Target {
        Entity frightWhomGen, fearN, nearby;
        Player player;
        BlockPos cell;
    }

    static Player player(BoryaEntity who) {
        return who.level()
            .getNearestPlayer(who.getX(), who.getY(), who.getZ(), 64.0, entity -> EntitySelector.NO_SPECTATORS.test(entity) && entity.isAlive());
    }

    static boolean stepBack(BoryaEntity who, Entity he) {
        if (!retreat(who, he.getX(), he.getZ())) return false;
        who.eyes().look2(he);
        return true;
    }

    static boolean stepBack(BoryaEntity who, Vec3 point) {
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
        return evenly(who, BlockPos.containing(who.getX() + dx, who.getY(), who.getZ() + dz));
    }

    static float turn(BoryaEntity who, double dx, double dz) {
        float angle = (float)(Mth.atan2(dz, dx) * 180.0F / (float)Math.PI) - 90.0F;
        who.setYRot(angle);
        who.setYBodyRot(angle);
        return angle;
    }

    static float sin(float angle) { return Mth.sin(angle); }
    static float cos(float angle) { return Mth.cos(angle); }
    static void strafe(BoryaEntity who, float speed) { who.getMoveControl().strafe(speed, 0.0F); }

    static void backInJump(BoryaEntity who, Entity he, BlockPos feet) {
        jumpAway(who, he.getX(), he.getZ(),
            (x, z) -> evenly(who, feet, BlockPos.containing(x, feet.getY(), z)),
            (x, z) -> who.setDeltaMovement(x, who.getDeltaMovement().y, z));
    }

    private static boolean evenly(BoryaEntity who, BlockPos cell) {
        return evenly(who, who.blockPosition(), cell);
    }

    private static boolean evenly(BoryaEntity who, BlockPos feet, BlockPos cell) {
        BlockState here = ErrandWorld.level(who).getBlockState(feet);
        BlockState there = ErrandWorld.level(who).getBlockState(cell);
        return levelGround(Terrain.wet(there), Terrain.climbable(there),
            () -> Terrain.standable(ErrandWorld.level(who), cell, who.getBbHeight(), there),
            feet.getY(), cell.getY(), () -> Terrain.footHeight(ErrandWorld.level(who), cell, there)
                - Terrain.footHeight(ErrandWorld.level(who), feet, here));
    }

    static Entity fearN(BoryaEntity who, double radius) {
        List<Mob> nearby = who.level()
            .getEntitiesOfClass(Mob.class, who.getBoundingBox().inflate(radius), actorValue -> actorValue.isAlive() && Lines.afraid(actorValue) && !Threat.threat(actorValue));
        return closest(nearby, radius, mob -> mob.distanceToSqr(who));
    }
}
