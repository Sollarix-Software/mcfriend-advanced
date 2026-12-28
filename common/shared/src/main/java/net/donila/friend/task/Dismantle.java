package net.donila.friend.task;

import net.donila.friend.platform.GameCompat;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Carved;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class Dismantle extends RemovalReach<ServerLevel, BlockPos, Direction, Vec3> {
    @Override ServerLevel world(BoryaEntity who) { return MinePort.server(who); }
    @Override boolean loaded(ServerLevel level, BlockPos cell) { return level.hasChunkAt(cell); }
    @Override boolean stands(ServerLevel level, BlockPos cell) { return Building.stands(level, cell); }
    @Override boolean occupied(ServerLevel level, BlockPos cell) {
        for (Player player : level.players()) {
            if (!player.isSpectator() && player.getBoundingBox().intersects(new AABB(cell).expandTowards(0, 1, 0))) return true;
        }
        return false;
    }
    @Override boolean grounded(BoryaEntity who) { return who.onGround(); }
    @Override void forget(BoryaEntity who, BlockPos cell) { who.building2().forgets(cell); }
    @Override List<BlockPos> remembered(BoryaEntity who) { return new ArrayList<>(who.building2().block2()); }
    @Override boolean remove(BoryaEntity who, ServerLevel level, BlockPos cell) { return Burrow.diggingOut(who, level, cell, this); }
    @Override void send(BoryaEntity who, BlockPos target) { ErrandWorld.send(who, target); }
    @Override void clearCracks(BoryaEntity who, BlockPos target) { who.level().destroyBlockProgress(who.getId(), target, -1); }
    @Override BlockPos frozen(BlockPos pos) { return pos.immutable(); }
    @Override int x(BlockPos pos) { return pos.getX(); }
    @Override int y(BlockPos pos) { return pos.getY(); }
    @Override int z(BlockPos pos) { return pos.getZ(); }
    @Override BlockPos cell(double x, double y, double z) { return BlockPos.containing(x, y, z); }
    @Override BlockPos offset(BlockPos pos, int x, int y, int z) { return pos.offset(x, y, z); }
    @Override BlockPos relative(BlockPos pos, Direction side) { return pos.relative(side); }
    @Override Iterable<Direction> horizontal() { return Plane.HORIZONTAL; }
    @Override Direction[] directions() { return Direction.values(); }
    @Override boolean collision(ServerLevel level, BlockPos pos) { return !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty(); }
    @Override boolean clear(Carved map, BlockPos pos) { return map.getBlockState(pos).getCollisionShape(map, pos).isEmpty(); }
    @Override Carved without(ServerLevel level, BlockPos pos) { return new Carved(level, Set.of(pos)); }
    @Override boolean safe(ServerLevel level, Carved map, BlockPos pos, double growth) {
        return loaded(level, pos) && !Terrain.wet(level, pos) && Terrain.standable(map == null ? level : map, pos, growth);
    }
    @Override boolean reachable(ServerLevel level, BoryaEntity who, BlockPos from, BlockPos block, Set<BlockPos> route) {
        Vec3 feet = from == null ? ErrandWorld.position(who) : ErrandWorld.bottom(from);
        Vec3 eyes = from == null ? ErrandWorld.eyes(who) : feet.add(0, who.getEyeHeight(), 0);
        return may(level, feet, eyes, block, route);
    }
    @Override double distance(BoryaEntity who, BlockPos from) {
        return ErrandWorld.position(who).distanceToSqr(ErrandWorld.bottom(from));
    }

    BlockPos foot(Vec3 point, double delta) { return BlockPos.containing(point.x, point.y + delta, point.z); }
    double height(Vec3 point) { return point.y; }
    boolean standsOn(Carved map, BlockPos p, double growth) { return Terrain.standable(map, p, growth); }
    boolean burning(ServerLevel world, BlockPos p) { return Terrain.burning(world, p); }
    double range(Vec3 point, BlockPos p) { return point.distanceTo(ErrandWorld.center(p)); }
    boolean clearRay(ServerLevel world, Vec3 eyes, BlockPos target, double x, double y, double z) {
        Vec3 point = new Vec3(target.getX() + x, target.getY() + y, target.getZ() + z);
        BlockHitResult ray = world.clip(GameCompat.blockRay(eyes, point));
        return ray.getType() == net.minecraft.world.phys.HitResult.Type.MISS || ray.getBlockPos().equals(target);
    }
}
