package net.donila.friend.task;

import net.donila.friend.module.AdAstraConditions;
import net.donila.friend.platform.PositionText;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

abstract class FollowWorld extends FollowTarget<BlockPos, Direction> {
    Vec3 notWillReachWhere;
    Player player;
    BlockPos aim;
    Vec3 aimedFrom;
    Vec3 youWas;
    Vec3 lookWhereTo;
    BlockPos fromTheSide;
    Vec3 youWasInTunnel;

    static final class Tunnel {
        Vec3 you, previous, towardHim, step;
        BlockPos start, here, side, goal;
        List<BlockPos> path;
    }

    static final class Destination {
        BlockPos footing, water, spot;
        Vec3 you;
        Predicate<BlockPos> allowed;
    }

    static double dot(Vec3 a, Vec3 b) {
        return a.dot(b);
    }

    static BlockPos atHeight(BlockPos pos, int y) {
        return new BlockPos(pos.getX(), y, pos.getZ());
    }

    boolean heardDigging(BoryaEntity who, long now) {
        return who.ears().take2(now, sound -> sound.who2() == player
                && sound.thisName(GameEvent.BLOCK_DESTROY)
                && closeDigging(sound.where().distanceTo(ErrandWorld.eyes(who)))) != null;
    }

    Player nearest(BoryaEntity who, double range) {
        return who.level().getNearestPlayer(who.getX(), who.getY(), who.getZ(), range,
            entity -> eligible(who, entity.getUUID(), who.allowsControl((Player)entity),
                !EntitySelector.NO_SPECTATORS.test(entity), entity.isAlive()));
    }

    void tooTired(BoryaEntity who) {
        this.player.displayClientMessage(Component.translatable("mcfriend.follow.tired",
            new Object[]{who.getBlockX(), who.getBlockY(), who.getBlockZ()}), false);
    }

    boolean breathable(BoryaEntity who) {
        if (AdAstraConditions.breathable(who.level(), BlockPos.containing(
                this.player.getX(), this.player.getEyeY(), this.player.getZ()))) return true;
        who.stop();
        AdAstraConditions.warnAboutOxygen(who);
        return false;
    }

    public Player boatCompanion() {
        return this.player;
    }

    static boolean wet3(BoryaEntity who) {
        return who.isInWater() || Terrain.wet(who.level(), who.blockPosition()) || Terrain.wet(who.level(), who.blockPosition().below());
    }

    BlockPos feet() { return ErrandWorld.block(player); }
    double playerY() { return player.getY(); }
    int y(BlockPos at) { return at.getY(); }
    boolean inFlight() { return flies(player); }
    String label(BlockPos at) { return PositionText.format(at); }
    double distance(BoryaEntity who, BlockPos at) { return ErrandWorld.distanceSquared(at, ErrandWorld.block(who)); }
    boolean supported() {
        return player.onGround() || player.isInWater() || player.onClimbable() || player.isPassenger();
    }
    BlockPos shift(BlockPos at, int height) { return at.above(height); }
    Iterable<Direction> sides() { return Plane.HORIZONTAL; }
    BlockPos beside(BlockPos at, Direction direction) { return at.relative(direction); }
    BlockPos footing(BoryaEntity who) { return Terrain.footing(who.level(), feet(), player.getBbHeight()); }
    double footHeight(BoryaEntity who, BlockPos at) { return Terrain.footHeight(who.level(), at); }
    boolean water(BoryaEntity who, BlockPos at) { return Terrain.wet(who.level(), at); }
    boolean clear(BoryaEntity who, BlockPos at) {
        return who.level().getBlockState(at).getCollisionShape(who.level(), at).isEmpty()
            && who.level().getFluidState(at).isEmpty();
    }

    static boolean flies(Player you) {
        return you.getAbilities().flying || you.isFallFlying();
    }

    static boolean grounded(BoryaEntity who) { return who.onGround(); }
}
