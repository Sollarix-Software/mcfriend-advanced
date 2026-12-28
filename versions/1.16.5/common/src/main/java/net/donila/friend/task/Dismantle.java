/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Carved;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Burrow;
import net.donila.friend.task.Building;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

final class Dismantle extends RemovalReach<ServerWorld, BlockPos, Direction, Vec3d> {
    @Override ServerWorld world(BoryaEntity who) { return MinePort.server(who); }
    @Override boolean loaded(ServerWorld level, BlockPos cell) { return level.isChunkLoaded(cell); }
    @Override boolean stands(ServerWorld level, BlockPos cell) { return Building.stands(level, cell); }
    @Override boolean occupied(ServerWorld level, BlockPos cell) {
        for (PlayerEntity player : level.getPlayers()) {
            if (!player.isSpectator() && player.getBoundingBox().intersects(new Box(cell).stretch(0, 1, 0))) return true;
        }
        return false;
    }
    @Override boolean grounded(BoryaEntity who) { return who.isOnGround(); }
    @Override void forget(BoryaEntity who, BlockPos cell) { who.building2().forgets(cell); }
    @Override List<BlockPos> remembered(BoryaEntity who) { return new ArrayList<>(who.building2().block2()); }
    @Override boolean remove(BoryaEntity who, ServerWorld level, BlockPos cell) { return Burrow.diggingOut(who, level, cell, this); }
    @Override void send(BoryaEntity who, BlockPos target) { ErrandWorld.send(who, target); }
    @Override void clearCracks(BoryaEntity who, BlockPos target) { who.getEntityWorld().setBlockBreakingInfo(who.getEntityId(), target, -1); }
    @Override BlockPos frozen(BlockPos pos) { return pos.toImmutable(); }
    @Override int x(BlockPos pos) { return pos.getX(); }
    @Override int y(BlockPos pos) { return pos.getY(); }
    @Override int z(BlockPos pos) { return pos.getZ(); }
    @Override BlockPos cell(double x, double y, double z) { return new BlockPos(x, y, z); }
    @Override BlockPos offset(BlockPos pos, int x, int y, int z) { return pos.add(x, y, z); }
    @Override BlockPos relative(BlockPos pos, Direction side) { return pos.offset(side); }
    @Override Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
    @Override Direction[] directions() { return Direction.values(); }
    @Override boolean collision(ServerWorld level, BlockPos pos) { return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(); }
    @Override boolean clear(Carved map, BlockPos pos) { return map.getBlockState(pos).getCollisionShape(map, pos).isEmpty(); }
    @Override Carved without(ServerWorld level, BlockPos pos) { return new Carved(level, Set.of(pos)); }
    @Override boolean safe(ServerWorld level, Carved map, BlockPos pos, double growth) {
        return loaded(level, pos) && !Terrain.wet(level, pos) && Terrain.standable(map == null ? level : map, pos, growth);
    }
    @Override boolean reachable(ServerWorld level, BoryaEntity who, BlockPos from, BlockPos block, Set<BlockPos> route) {
        Vec3d feet = from == null ? ErrandWorld.position(who) : ErrandWorld.bottom(from);
        Vec3d eyes = from == null ? ErrandWorld.eyes(who) : feet.add(0, who.getStandingEyeHeight(), 0);
        return may(level, feet, eyes, block, route);
    }
    @Override double distance(BoryaEntity who, BlockPos from) {
        return ErrandWorld.position(who).squaredDistanceTo(ErrandWorld.bottom(from));
    }

    BlockPos foot(Vec3d point, double delta) { return new BlockPos(point.x, point.y + delta, point.z); }
    double height(Vec3d point) { return point.y; }
    boolean standsOn(Carved map, BlockPos p, double growth) { return Terrain.standable(map, p, growth); }
    boolean burning(ServerWorld world, BlockPos p) { return Terrain.burning(world, p); }
    double range(Vec3d point, BlockPos p) { return point.distanceTo(ErrandWorld.center(p)); }
    boolean clearRay(ServerWorld world, Vec3d eyes, BlockPos target, double x, double y, double z) {
        Vec3d point = new Vec3d(target.getX() + x, target.getY() + y, target.getZ() + z);
        BlockHitResult ray = world.raycast(new RaycastContext(eyes, point, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, (net.minecraft.entity.Entity)null));
        return ray.getType() == HitResult.Type.MISS || ray.getBlockPos().equals(target);
    }
}
