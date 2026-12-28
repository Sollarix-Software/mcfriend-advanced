package net.donila.friend.move;

import java.util.Map;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public final class Flood
implements Hazard {
    public static final int CLEAR = 3;
    public static final int COLD = 4;
    public static final Flood NONE = new Flood(Map.of());
    private final Map<Long, Byte> levels;

    private Flood(Map<Long, Byte> levels) {
        this.levels = levels;
    }

    public boolean flowing() {
        return !this.levels.isEmpty();
    }

    public static Hazard wet(final BlockView level) {
        return new Hazard(){
            @Override
            public int body(BlockPos feet) {
                return Terrain.wet(level, feet) || Terrain.wet(level, feet.up()) ? 0 : 4;
            }

            @Override
            public double toll(BlockPos feet, double walkCost) {
                return 0.0;
            }
        };
    }

    @Override
    public int body(BlockPos feet) {
        return Math.min(this.at(feet), this.at(feet.up()));
    }

    @Override
    public double toll(BlockPos feet, double walkCost) {
        return WaterSpread.cost(body(feet), walkCost);
    }

    private int at(BlockPos pos) {
        Byte level = this.levels.get(pos.asLong());
        return level == null ? 4 : (int)level.byteValue();
    }

    public static Flood around(ServerWorld level, BlockPos centre) {
        WaterSpread.Scan<BlockPos, Direction> water = new WaterSpread.Scan<BlockPos, Direction>() {
            private final BlockPos.Mutable cell = new BlockPos.Mutable();
            private WorldChunk full;
            private ChunkSection section;

            BlockPos offset(BlockPos p, int x, int y, int z) { return p.add(x, y, z); }
            Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
            BlockPos relative(BlockPos p, Direction side) { return p.offset(side); }
            long key(BlockPos p) { return p.asLong(); }
            boolean holds(BlockPos p) { return Flood.holds(level, p); }
            boolean open(BlockPos p) { return level.getBlockState(p).getCollisionShape(level, p).isEmpty(); }

            @Override boolean chunk(int x, int z) {
                full = level.getChunkManager().getWorldChunk(x, z);
                return full != null;
            }

            @Override boolean section(int y) {
                if (y < 0 || y >= full.getSectionArray().length) return false;
                section = full.getSectionArray()[y];
                return section != null && !section.isEmpty()
                    && section.hasAny(state -> state.getFluidState().isIn(FluidTags.WATER));
            }

            @Override WaterSpread.Flow<BlockPos> scheduled(int x, int y, int z) {
                FluidState fluid = section.getBlockState(x & 15, y & 15, z & 15).getFluidState();
                if (!fluid.isIn(FluidTags.WATER)) return null;
                cell.set(x, y, z);
                if (!(level.getFluidTickScheduler().isScheduled(cell, Fluids.WATER)
                        || level.getFluidTickScheduler().isScheduled(cell, Fluids.FLOWING_WATER))) return null;
                return new WaterSpread.Flow<>(cell.toImmutable(), fluid.getLevel(), fluid.isStill());
            }
        };
        Map<Long, Byte> levels = water.scan(centre.getX(), centre.getY(), centre.getZ());
        return levels.isEmpty() ? NONE : new Flood(levels);
    }

    private static boolean holds(ServerWorld level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.canBucketPlace((Fluid)Fluids.WATER);
    }
}
