package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

final class PlaysWithCrystals extends CrystalRoutine<BlockPos> {
    Iterable<BlockPos> amethyst(BoryaEntity who) { return who.building22().amethyst(); }
    Iterable<BlockPos> crystals(BoryaEntity who) { return who.building22().crystal2(who); }
    BlockPos above(BlockPos point) { return point.above(); }
    BlockPos below(BoryaEntity who) { return ErrandWorld.block(who).below(); }
    boolean standable(BoryaEntity who, BlockPos point) {
        return Terrain.standable(ErrandWorld.level(who), point, who.getBbHeight());
    }
    boolean crystal(BoryaEntity who, BlockPos point) {
        return Buildings.crystal(ErrandWorld.level(who).getBlockState(point));
    }
    boolean amethystUnderfoot(BoryaEntity who) {
        BlockState under = who.level().getBlockState(below(who));
        return under.is(Blocks.AMETHYST_BLOCK) || under.is(Blocks.BUDDING_AMETHYST);
    }
    String name(BlockPos point) { return point.toShortString(); }
    double distance(BoryaEntity who, BlockPos point) {
        return ErrandWorld.center(point).distanceTo(ErrandWorld.position(who));
    }
    double distanceSquared(BoryaEntity who, BlockPos point) {
        return ErrandWorld.distanceSquared(point, ErrandWorld.block(who));
    }
    void send(BoryaEntity who, BlockPos point) { ErrandWorld.send(who, point); }
    void release(BoryaEntity who, BlockPos point) { Gaze.release2(who, ErrandWorld.center(point)); }
    void speak(BoryaEntity who, BlockPos point) { who.lookForNowSay(ErrandWorld.center(point), this); }
    void swing(BoryaEntity who) { who.swing(InteractionHand.MAIN_HAND); }

    void look(BoryaEntity who, BlockPos block) {
        Vec3 point = ErrandWorld.center(block);
        Gaze.at(who, point);
        Vec3 look = who.eyes().point();
        if (look == null || look.distanceToSqr(point) > 1.0E-4) who.eyes().look2(point, false);
    }

    void sound(BoryaEntity who, BlockPos where, float howAtWalking) {
        who.level().playSound(null, where, SoundEvents.AMETHYST_BLOCK_STEP, SoundSource.BLOCKS, 1.0F, 1.0F);
        who.level().playSound(null, where, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.3F, howAtWalking);
    }

    BlockPos place3(BoryaEntity who, BlockPos toward) {
        Vec3 middle = Vec3.atCenterOf(toward);
        return Spots.near(
            who.level(),
            Spots.of(who.level()),
            toward,
            1,
            2,
            2,
            2,
            who.blockPosition(),
            who.getBbHeight(),
            where -> Vec3.atBottomCenterOf(where).distanceTo(middle) <= 2.2
        );
    }
}
