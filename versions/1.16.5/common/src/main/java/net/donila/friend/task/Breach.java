/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.List;
import java.util.Set;
import net.donila.friend.move.Terrain;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;

public final class Breach {
    private Breach() {}

    public static Result found(ServerWorld world, BlockPos borya, Set<BlockPos> home, List<BlockPos> angry, int falls, Set<BlockPos> past) {
        return SEARCH.search(world, borya, home, angry, falls, past);
    }

    private static final BreachSearch<ServerWorld, BlockPos, Direction> SEARCH = new BreachSearch<ServerWorld, BlockPos, Direction>() {
        Result answer(Kind kind, BlockPos door, BlockPos inside, int cells) { return new Result(kind, door, inside, cells); }
        long pack(BlockPos p) { return p.asLong(); }
        BlockPos unpack(long key) { return BlockPos.fromLong(key); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
        Direction opposite(Direction d) { return d.getOpposite(); }
        int dx(Direction d) { return d.getOffsetX(); }
        int dz(Direction d) { return d.getOffsetZ(); }
        BlockPos relative(BlockPos p, Direction d) { return p.offset(d); }
        BlockPos above(BlockPos p, int dy) { return p.up(dy); }
        Direction facing(ServerWorld world, BlockPos door) { return world.getBlockState(door).get(DoorBlock.FACING); }
        boolean loaded(ServerWorld world, int x, int z) { return world.getChunkManager().getWorldChunk(x, z) != null; }
        double startingHeight(ServerWorld world, BlockPos p) { return Terrain.footHeight(world, p); }
        boolean clear(ServerWorld world, BlockPos p, double from, double to) { return Terrain.clearBand(world, p, from, to); }
        double feet(ServerWorld world, BlockPos p) { return Breach.feet(world, p); }
        boolean doorBothers(ServerWorld world, BlockPos p, Direction d, boolean enters) { return Breach.doorBothers(world, p, d, enters); }
        boolean doorHome(ServerWorld world, BlockPos p, Set<BlockPos> home) { return Breach.doorHome(world, p, home); }
    };

    private static double feet(ServerWorld world3, BlockPos where) {
        BlockState s = world3.getBlockState(where);
        if (Breach.closesGate(s) || Breach.closesGate(world3.getBlockState(where.up())) || s.getBlock() instanceof DoorBlock && s.get((Property)DoorBlock.HALF) == DoubleBlockHalf.UPPER || world3.getBlockState(where.down()).getBlock() instanceof DoorBlock) {
            return Double.NaN;
        }
        boolean may = Terrain.wet(s) ? !Terrain.wet((BlockView)world3, where.up()) && Terrain.fits((BlockView)world3, where, BreachSearch.GROWTH, s) : Terrain.fits((BlockView)world3, where, BreachSearch.GROWTH, s) && Terrain.supported((BlockView)world3, where, s);
        return may ? Terrain.footHeight((BlockView)world3, where, s) : Double.NaN;
    }

    private static boolean closesGate(BlockState s) {
        return s.getBlock() instanceof FenceGateBlock && (Boolean)s.get((Property)FenceGateBlock.OPEN) == false;
    }

    private static boolean doorBothers(ServerWorld world3, BlockPos cell, Direction move2, boolean enters) {
        return Terrain.doorBars((BlockView)world3, cell, move2, enters, BreachSearch.WIDTH) || Terrain.doorBars((BlockView)world3, cell.up(), move2, enters, BreachSearch.WIDTH);
    }

    static boolean doorHome(ServerWorld world3, BlockPos where, Set<BlockPos> home) {
        BlockState s = world3.getBlockState(where);
        if (!Terrain.openableDoor(s) || s.get((Property)DoorBlock.HALF) != DoubleBlockHalf.LOWER || !((Boolean)s.get((Property)DoorBlock.OPEN)).booleanValue()) {
            return false;
        }
        Direction along = (Direction)s.get((Property)DoorBlock.FACING);
        return home.contains(where.offset(along)) || home.contains(where.offset(along.getOpposite()));
    }

    public record Result(Kind kind, BlockPos door, BlockPos fromInside, int cell2) {
    }

    public static enum Kind {
        CLOSES,
        HOLE,
        DOOR;

    }
}

