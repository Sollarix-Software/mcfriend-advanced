package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Zones;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

final class Tell extends HouseReport<BlockPos, Vec3> {
    private ServerLevel world(BoryaEntity who) { return (ServerLevel) ErrandWorld.level(who); }
    List<BlockPos> places(BoryaEntity who, Zones.Zone zone) {
        return HomeGuess.place2(world(who), zone, who.getBbHeight());
    }
    Placed placed(BoryaEntity who) { return Placed.of(world(who)); }
    boolean exists(Placed mark, BlockPos point) { return mark.exists(point); }
    BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    int x(BlockPos block) { return block.getX(); }
    int y(BlockPos block) { return block.getY(); }
    int z(BlockPos block) { return block.getZ(); }
    String label(BlockPos block) { return block.toShortString(); }
    double distance(BoryaEntity who, BlockPos block) { return ErrandWorld.distanceSquared(block, ErrandWorld.block(who)); }
    BlockPos ground(BoryaEntity who, int x, int z, int y) {
        return Spots.ground(world(who), x, z, y, 3, 1, ErrandWorld.height(who));
    }
    BlockPos playerBlock() { return owner.player == null ? null : ErrandWorld.block(owner.player); }
    BlockPos current(BoryaEntity who) { return ErrandWorld.block(who); }
    boolean send(BoryaEntity who, BlockPos point) { return ErrandWorld.send(who, point); }
    boolean visible(BoryaEntity who, BlockPos point) { return Sights.sawInCell(who, point); }
    boolean visible(BoryaEntity who, long point) { return Sights.sawInCell(who, BlockPos.of(point)); }
    Vec3 center(BlockPos block) { return ErrandWorld.center(block); }
    Vec3 vector(double x, double y, double z) { return new Vec3(x, y, z); }
    double vx(Vec3 point) { return point.x; }
    double vz(Vec3 point) { return point.z; }
    Vec3 eye(BoryaEntity who) { return ErrandWorld.eyes(who); }
    Vec3 playerPosition() { return ErrandWorld.position(owner.player); }
    Vec3 location(HomeEvents.Thing thing) { return thing.where(); }
    void lookAt(BoryaEntity who, Vec3 target) { who.eyes().look2(target, false); }
    double moved(Vec3 from) { return playerPosition().distanceToSqr(from); }
    double wrap(double angle) { return Mth.wrapDegrees(angle); }

    BlockPos nearby(BoryaEntity who, Spots.Columns columns, boolean requireSight) {
        return Spots.near(ErrandWorld.level(who), columns, playerBlock(), 1, 2, 4, 3, current(who),
            ErrandWorld.height(who), place -> !requireSight || Sights.sawFromThere(who, place, owner.player));
    }

    Vec3 roomPoint(BoryaEntity who, Vec3 eye2, double angle, double lift) {
        Vec3 whereTo = new Vec3(Math.cos(angle), lift, Math.sin(angle)).normalize();
        BlockHitResult wall = who.level().clip(new ClipContext(eye2, eye2.add(whereTo.scale(12.0)), Block.VISUAL, Fluid.NONE, who));
        return wall.getType() == Type.MISS ? eye2.add(whereTo.scale(6.0)) : wall.getLocation();
    }

    boolean wall(BoryaEntity who, BlockPos p) {
        ServerLevel world3 = world(who);
        BlockState s = world3.getBlockState(p);
        if (!HomeGuess.furniture(s) && !(s.getBlock() instanceof DoorBlock) && s.getLightEmission() <= 0) {
            VoxelShape form = s.getCollisionShape(world3, p);
            return !form.isEmpty() && form.max(Axis.Y) > 0.5;
        } else {
            return false;
        }
    }
}
