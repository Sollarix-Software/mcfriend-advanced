package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Gaze;
import net.donila.friend.task.Spots;
import net.donila.friend.task.Buildings;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;

final class PlaysWithCrystals extends CrystalRoutine<BlockPos> {
    Iterable<BlockPos> amethyst(BoryaEntity who) { return who.building22().amethyst(); }
    Iterable<BlockPos> crystals(BoryaEntity who) { return who.building22().crystal2(who); }
    BlockPos above(BlockPos point) { return point.up(); }
    BlockPos below(BoryaEntity who) { return ErrandWorld.block(who).down(); }
    boolean standable(BoryaEntity who, BlockPos point) {
        return Terrain.standable(ErrandWorld.level(who), point, who.getHeight());
    }
    boolean crystal(BoryaEntity who, BlockPos point) {
        return Buildings.crystal(ErrandWorld.level(who).getBlockState(point));
    }
    boolean amethystUnderfoot(BoryaEntity who) {
        return false; // Vanilla 1.16.5 has no amethyst.
    }
    String name(BlockPos point) { return PositionText.format(point); }
    double distance(BoryaEntity who, BlockPos point) {
        return ErrandWorld.center(point).distanceTo(ErrandWorld.position(who));
    }
    double distanceSquared(BoryaEntity who, BlockPos point) {
        return ErrandWorld.distanceSquared(point, ErrandWorld.block(who));
    }
    void send(BoryaEntity who, BlockPos point) { ErrandWorld.send(who, point); }
    void release(BoryaEntity who, BlockPos point) { Gaze.release2(who, ErrandWorld.center(point)); }
    void speak(BoryaEntity who, BlockPos point) { who.lookForNowSay(ErrandWorld.center(point), this); }
    void swing(BoryaEntity who) { who.swingHand(Hand.MAIN_HAND); }

    void look(BoryaEntity who, BlockPos block) {
        Vec3d point = ErrandWorld.center(block);
        Gaze.at(who, point);
        Vec3d look = who.eyes().point();
        if (look == null || look.squaredDistanceTo(point) > 1.0E-4) who.eyes().look2(point, false);
    }

    void sound(BoryaEntity who, BlockPos where, float howAtWalking) {
        who.getEntityWorld().playSound(null, where, SoundEvents.BLOCK_STONE_STEP, SoundCategory.BLOCKS, 1.0f, 1.0f);
        who.getEntityWorld().playSound(null, where, SoundEvents.BLOCK_GLASS_STEP, SoundCategory.BLOCKS, 1.3f, howAtWalking);
    }

    BlockPos place3(BoryaEntity who, BlockPos toward) {
        Vec3d middle = Vec3d.ofCenter((Vec3i)toward);
        return Spots.near((BlockView)who.getEntityWorld(), Spots.of(who.getEntityWorld()), toward, 1, 2, 2, 2, who.getBlockPos(), who.getHeight(), where -> Vec3d.ofBottomCenter((Vec3i)where).distanceTo(middle) <= 2.2);
    }
}
