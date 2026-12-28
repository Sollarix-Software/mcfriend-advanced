package net.donila.friend.task;

import java.util.List;
import java.util.Set;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

public final class Breach {
    private Breach() {}

    public static Result found(ServerLevel world, BlockPos borya, Set<BlockPos> home, List<BlockPos> angry, int falls, Set<BlockPos> past) {
        return SEARCH.search(world, borya, home, angry, falls, past);
    }

    private static final BreachSearch<ServerLevel, BlockPos, Direction> SEARCH = new BreachSearch<ServerLevel, BlockPos, Direction>() {
        Result answer(Kind kind, BlockPos door, BlockPos inside, int cells) { return new Result(kind, door, inside, cells); }
        long pack(BlockPos p) { return p.asLong(); }
        BlockPos unpack(long key) { return BlockPos.of(key); }
        int x(BlockPos p) { return p.getX(); }
        int y(BlockPos p) { return p.getY(); }
        int z(BlockPos p) { return p.getZ(); }
        Iterable<Direction> horizontal() { return Plane.HORIZONTAL; }
        Direction opposite(Direction d) { return d.getOpposite(); }
        int dx(Direction d) { return d.getStepX(); }
        int dz(Direction d) { return d.getStepZ(); }
        BlockPos relative(BlockPos p, Direction d) { return p.relative(d); }
        BlockPos above(BlockPos p, int dy) { return p.above(dy); }
        Direction facing(ServerLevel world, BlockPos door) { return world.getBlockState(door).getValue(DoorBlock.FACING); }
        boolean loaded(ServerLevel world, int x, int z) { return world.getChunkSource().getChunkNow(x, z) != null; }
        double startingHeight(ServerLevel world, BlockPos p) { return Terrain.footHeight(world, p); }
        boolean clear(ServerLevel world, BlockPos p, double from, double to) { return Terrain.clearBand(world, p, from, to); }
        double feet(ServerLevel world, BlockPos p) { return Breach.feet(world, p); }
        boolean doorBothers(ServerLevel world, BlockPos p, Direction d, boolean enters) { return Breach.doorBothers(world, p, d, enters); }
        boolean doorHome(ServerLevel world, BlockPos p, Set<BlockPos> home) { return Breach.doorHome(world, p, home); }
    };

    private static double feet(ServerLevel world3, BlockPos where) {
        BlockState s = world3.getBlockState(where);
        if (!closesGate(s)
            && !closesGate(world3.getBlockState(where.above()))
            && (!(s.getBlock() instanceof DoorBlock) || s.getValue(DoorBlock.HALF) != DoubleBlockHalf.UPPER)
            && !(world3.getBlockState(where.below()).getBlock() instanceof DoorBlock)) {
            boolean may = Terrain.wet(s)
                ? !Terrain.wet(world3, where.above()) && Terrain.fits(world3, where, BreachSearch.GROWTH, s)
                : Terrain.fits(world3, where, BreachSearch.GROWTH, s) && Terrain.supported(world3, where, s);
            return may ? Terrain.footHeight(world3, where, s) : Double.NaN;
        } else {
            return Double.NaN;
        }
    }

    private static boolean closesGate(BlockState s) {
        return s.getBlock() instanceof FenceGateBlock && !(Boolean)s.getValue(FenceGateBlock.OPEN);
    }

    private static boolean doorBothers(ServerLevel world3, BlockPos cell, Direction move2, boolean enters) {
        return Terrain.doorBars(world3, cell, move2, enters, BreachSearch.WIDTH) || Terrain.doorBars(world3, cell.above(), move2, enters, BreachSearch.WIDTH);
    }

    static boolean doorHome(ServerLevel world3, BlockPos where, Set<BlockPos> home) {
        BlockState s = world3.getBlockState(where);
        if (Terrain.openableDoor(s) && s.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER && (Boolean)s.getValue(DoorBlock.OPEN)) {
            Direction along = (Direction)s.getValue(DoorBlock.FACING);
            return home.contains(where.relative(along)) || home.contains(where.relative(along.getOpposite()));
        } else {
            return false;
        }
    }

    public enum Kind {
        CLOSES,
        HOLE,
        DOOR;
    }

    public record Result(Breach.Kind kind, BlockPos door, BlockPos fromInside, int cell2) {
    }
}
