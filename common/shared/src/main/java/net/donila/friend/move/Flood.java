package net.donila.friend.move;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

public final class Flood implements Hazard {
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

    public static Hazard wet(BlockGetter level) {
        return new Hazard() {
            @Override
            public int body(BlockPos feet) {
                return !Terrain.wet(level, feet) && !Terrain.wet(level, feet.above()) ? 4 : 0;
            }

            @Override
            public double toll(BlockPos feet, double walkCost) {
                return 0.0;
            }
        };
    }

    @Override
    public int body(BlockPos feet) {
        return Math.min(this.at(feet), this.at(feet.above()));
    }

    @Override
    public double toll(BlockPos feet, double walkCost) {
        return WaterSpread.cost(body(feet), walkCost);
    }

    private int at(BlockPos pos) {
        Byte level = this.levels.get(pos.asLong());
        return level == null ? 4 : level;
    }

    public static Flood around(ServerLevel level, BlockPos centre) {
        WaterSpread.Scan<BlockPos, Direction> water = new WaterSpread.Scan<BlockPos, Direction>() {
            private final MutableBlockPos cell = new MutableBlockPos();
            private LevelChunk full;
            private LevelChunkSection section;

            BlockPos offset(BlockPos p, int x, int y, int z) { return p.offset(x, y, z); }
            Iterable<Direction> horizontal() { return Plane.HORIZONTAL; }
            BlockPos relative(BlockPos p, Direction side) { return p.relative(side); }
            long key(BlockPos p) { return p.asLong(); }
            boolean holds(BlockPos p) { return Flood.holds(level, p); }
            boolean open(BlockPos p) { return level.getBlockState(p).getCollisionShape(level, p).isEmpty(); }

            @Override boolean chunk(int x, int z) {
                full = level.getChunkSource().getChunkNow(x, z);
                return full != null;
            }

            @Override boolean section(int y) {
                int index = full.getSectionIndexFromSectionY(y);
                if (index < 0 || index >= full.getSections().length) return false;
                section = full.getSections()[index];
                return section != null && !section.hasOnlyAir()
                    && section.maybeHas(state -> state.getFluidState().is(FluidTags.WATER));
            }

            @Override WaterSpread.Flow<BlockPos> scheduled(int x, int y, int z) {
                FluidState fluid = section.getBlockState(x & 15, y & 15, z & 15).getFluidState();
                if (!fluid.is(FluidTags.WATER)) return null;
                cell.set(x, y, z);
                if (!(level.getFluidTicks().hasScheduledTick(cell, Fluids.WATER)
                        || level.getFluidTicks().hasScheduledTick(cell, Fluids.FLOWING_WATER))) return null;
                return new WaterSpread.Flow<>(cell.immutable(), fluid.getAmount(), fluid.isSource());
            }
        };
        Map<Long, Byte> levels = water.scan(centre.getX(), centre.getY(), centre.getZ());
        return levels.isEmpty() ? NONE : new Flood(levels);
    }

    private static boolean holds(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().isEmpty() && state.canBeReplaced(Fluids.WATER);
    }
}
