package net.donila.friend.task;

import net.donila.friend.platform.PositionText;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeGuess;
import net.donila.friend.home.Placed;
import net.donila.friend.home.Zones;
import net.donila.friend.task.Sights;
import net.donila.friend.task.Spots;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.RaycastContext;

final class Tell extends HouseReport<BlockPos, Vec3d> {
    private ServerWorld world(BoryaEntity who) { return (ServerWorld) ErrandWorld.level(who); }
    List<BlockPos> places(BoryaEntity who, Zones.Zone zone) {
        return HomeGuess.place2(world(who), zone, who.getHeight());
    }
    Placed placed(BoryaEntity who) { return Placed.of(world(who)); }
    boolean exists(Placed mark, BlockPos point) { return mark.exists(point); }
    BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    int x(BlockPos block) { return block.getX(); }
    int y(BlockPos block) { return block.getY(); }
    int z(BlockPos block) { return block.getZ(); }
    String label(BlockPos block) { return PositionText.format(block); }
    double distance(BoryaEntity who, BlockPos block) { return ErrandWorld.distanceSquared(block, ErrandWorld.block(who)); }
    BlockPos ground(BoryaEntity who, int x, int z, int y) {
        return Spots.ground(world(who), x, z, y, 3, 1, ErrandWorld.height(who));
    }
    BlockPos playerBlock() { return owner.player == null ? null : ErrandWorld.block(owner.player); }
    BlockPos current(BoryaEntity who) { return ErrandWorld.block(who); }
    boolean send(BoryaEntity who, BlockPos point) { return ErrandWorld.send(who, point); }
    boolean visible(BoryaEntity who, BlockPos point) { return Sights.sawInCell(who, point); }
    boolean visible(BoryaEntity who, long point) { return Sights.sawInCell(who, BlockPos.fromLong(point)); }
    Vec3d center(BlockPos block) { return ErrandWorld.center(block); }
    Vec3d vector(double x, double y, double z) { return new Vec3d(x, y, z); }
    double vx(Vec3d point) { return point.x; }
    double vz(Vec3d point) { return point.z; }
    Vec3d eye(BoryaEntity who) { return ErrandWorld.eyes(who); }
    Vec3d playerPosition() { return ErrandWorld.position(owner.player); }
    Vec3d location(HomeEvents.Thing thing) { return thing.where(); }
    void lookAt(BoryaEntity who, Vec3d target) { who.eyes().look2(target, false); }
    double moved(Vec3d from) { return playerPosition().squaredDistanceTo(from); }
    double wrap(double angle) { return MathHelper.wrapDegrees(angle); }

    BlockPos nearby(BoryaEntity who, Spots.Columns columns, boolean requireSight) {
        return Spots.near(ErrandWorld.level(who), columns, playerBlock(), 1, 2, 4, 3, current(who),
            ErrandWorld.height(who), place -> !requireSight || Sights.sawFromThere(who, place, owner.player));
    }

    Vec3d roomPoint(BoryaEntity who, Vec3d eye2, double angle, double lift) {
        Vec3d whereTo = new Vec3d(Math.cos(angle), lift, Math.sin(angle)).normalize();
        BlockHitResult wall = who.getEntityWorld().raycast(new RaycastContext(eye2, eye2.add(whereTo.multiply(12.0)), RaycastContext.ShapeType.VISUAL, RaycastContext.FluidHandling.NONE, (Entity)who));
        return wall.getType() == HitResult.Type.MISS ? eye2.add(whereTo.multiply(6.0)) : wall.getPos();
    }

    boolean wall(BoryaEntity who, BlockPos p) {
        ServerWorld world3 = world(who);
        BlockState s = world3.getBlockState(p);
        if (HomeGuess.furniture(s) || s.getBlock() instanceof DoorBlock || s.getLuminance() > 0) {
            return false;
        }
        VoxelShape form = s.getCollisionShape((BlockView)world3, p);
        return !form.isEmpty() && form.getMax(Direction.Axis.Y) > 0.5;
    }
}
