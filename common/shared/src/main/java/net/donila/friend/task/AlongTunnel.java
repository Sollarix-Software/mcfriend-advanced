package net.donila.friend.task;

import java.util.List;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

final class AlongTunnel extends TunnelPath<Level, BlockPos, Direction> {
    private AlongTunnel(Level world, BlockPos you, double height) { super(world, you, height); }

    static AlongTunnel offFrom(Level world, BlockPos you, BlockPos he, double height) {
        AlongTunnel tunnel = new AlongTunnel(world, you, height);
        tunnel.search(he);
        return tunnel;
    }

    long packed(BlockPos pos) { return pos.asLong(); }
    BlockPos unpack(long key) { return BlockPos.of(key); }
    int x(BlockPos pos) { return pos.getX(); }
    int z(BlockPos pos) { return pos.getZ(); }
    BlockPos above(BlockPos pos, int n) { return pos.above(n); }
    BlockPos side(BlockPos pos, Direction d) { return pos.relative(d); }
    Iterable<Direction> horizontal() { return Plane.HORIZONTAL; }
    boolean stands(Level world, BlockPos pos, double height) { return Terrain.standable(world, pos, height); }
    boolean clear(Level world, BlockPos pos) { return Terrain.passable(world, pos); }
    boolean stalactite(Level world, BlockPos pos) { return Cramped.underStalactite(world, pos); }

    List<BlockPos> pathPast(Vec3 step) {
        Vec3 direction = step.lengthSqr() < 1.0E-6 ? Vec3.ZERO : step.normalize();
        return ahead(direction.x, direction.z);
    }

    static BlockPos cell(Level world3, BlockPos feet, double growth) {
        for (BlockPos toward : List.of(feet, feet.below(), feet.above())) {
            if (Terrain.standable(world3, toward, growth)) {
                return toward;
            }
        }

        return null;
    }
}
