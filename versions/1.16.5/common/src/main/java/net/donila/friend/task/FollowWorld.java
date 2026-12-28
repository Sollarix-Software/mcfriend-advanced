package net.donila.friend.task;

import net.donila.friend.platform.PositionText;
import net.minecraft.world.event.GameEvent;
import net.minecraft.text.TranslatableText;

import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;

abstract class FollowWorld extends FollowTarget<BlockPos, Direction> {
    Vec3d notWillReachWhere;
    PlayerEntity player;
    BlockPos aim;
    Vec3d aimedFrom;
    Vec3d youWas;
    Vec3d lookWhereTo;
    BlockPos fromTheSide;
    Vec3d youWasInTunnel;

    static final class Tunnel {
        Vec3d you, previous, towardHim, step;
        BlockPos start, here, side, goal;
        List<BlockPos> path;
    }

    static final class Destination {
        BlockPos footing, water, spot;
        Vec3d you;
        Predicate<BlockPos> allowed;
    }

    static double dot(Vec3d a, Vec3d b) {
        return a.dotProduct(b);
    }

    static BlockPos atHeight(BlockPos pos, int y) {
        return new BlockPos(pos.getX(), y, pos.getZ());
    }

    boolean heardDigging(BoryaEntity who, long now) {
        return who.ears().take2(now, sound -> sound.who2() == player
                && sound.thisName(GameEvent.BLOCK_DESTROY)
                && closeDigging(sound.where().distanceTo(ErrandWorld.eyes(who)))) != null;
    }

    PlayerEntity nearest(BoryaEntity who, double range) {
        return who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), range,
            entity -> eligible(who, entity.getUuid(), who.allowsControl((PlayerEntity)entity),
                !EntityPredicates.EXCEPT_SPECTATOR.test(entity), entity.isAlive()));
    }

    void tooTired(BoryaEntity who) {
        this.player.sendMessage(new TranslatableText("mcfriend.follow.tired",
            who.getBlockPos().getX(), who.getBlockPos().getY(), who.getBlockPos().getZ()), false);
    }

    boolean breathable(BoryaEntity who) { return true; }

    public PlayerEntity boatCompanion() {
        return this.player;
    }

    static boolean wet3(BoryaEntity who) {
        return who.isTouchingWater() || Terrain.wet((BlockView)who.getEntityWorld(), who.getBlockPos()) || Terrain.wet((BlockView)who.getEntityWorld(), who.getBlockPos().down());
    }

    BlockPos feet() { return ErrandWorld.block(player); }
    double playerY() { return player.getY(); }
    int y(BlockPos at) { return at.getY(); }
    boolean inFlight() { return flies(player); }
    String label(BlockPos at) { return PositionText.format(at); }
    double distance(BoryaEntity who, BlockPos at) { return ErrandWorld.distanceSquared(at, ErrandWorld.block(who)); }
    boolean supported() {
        return player.isOnGround() || player.isTouchingWater() || player.isClimbing() || player.hasVehicle();
    }
    BlockPos shift(BlockPos at, int height) { return at.up(height); }
    Iterable<Direction> sides() { return Direction.Type.HORIZONTAL; }
    BlockPos beside(BlockPos at, Direction direction) { return at.offset(direction); }
    BlockPos footing(BoryaEntity who) { return Terrain.footing(who.getEntityWorld(), feet(), player.getHeight()); }
    double footHeight(BoryaEntity who, BlockPos at) { return Terrain.footHeight(who.getEntityWorld(), at); }
    boolean water(BoryaEntity who, BlockPos at) { return Terrain.wet(who.getEntityWorld(), at); }
    boolean clear(BoryaEntity who, BlockPos at) {
        return who.getEntityWorld().getBlockState(at).getCollisionShape(who.getEntityWorld(), at).isEmpty()
            && who.getEntityWorld().getFluidState(at).isEmpty();
    }

    static boolean flies(PlayerEntity you) {
        return you.abilities.flying || you.isFallFlying();
    }

    static boolean grounded(BoryaEntity who) { return who.isOnGround(); }
}
