/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.List;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Cramped;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

final class AlongTunnel extends TunnelPath<World, BlockPos, Direction> {
    private AlongTunnel(World world, BlockPos you, double height) { super(world, you, height); }

    static AlongTunnel offFrom(World world, BlockPos you, BlockPos he, double height) {
        AlongTunnel tunnel = new AlongTunnel(world, you, height);
        tunnel.search(he);
        return tunnel;
    }

    long packed(BlockPos pos) { return pos.asLong(); }
    BlockPos unpack(long key) { return BlockPos.fromLong(key); }
    int x(BlockPos pos) { return pos.getX(); }
    int z(BlockPos pos) { return pos.getZ(); }
    BlockPos above(BlockPos pos, int n) { return pos.up(n); }
    BlockPos side(BlockPos pos, Direction d) { return pos.offset(d); }
    Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
    boolean stands(World world, BlockPos pos, double height) { return Terrain.standable(world, pos, height); }
    boolean clear(World world, BlockPos pos) { return Terrain.passable(world, pos); }
    boolean stalactite(World world, BlockPos pos) { return Cramped.underStalactite(world, pos); }

    List<BlockPos> pathPast(Vec3d step) {
        Vec3d direction = step.lengthSquared() < 1.0E-6 ? Vec3d.ZERO : step.normalize();
        return ahead(direction.x, direction.z);
    }

    static BlockPos cell(World world3, BlockPos feet, double growth) {
        for (BlockPos toward : List.of(feet, feet.down(), feet.up())) {
            if (!Terrain.standable((BlockView)world3, toward, growth)) continue;
            return toward;
        }
        return null;
    }
}
