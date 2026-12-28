package net.donila.friend.move;

import java.util.function.Predicate;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.FluidState;
import net.minecraft.fluid.Fluids;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkSectionPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public final class Heat extends HeatMap<BlockPos, Direction> implements Hazard {
    public static final Heat NONE = new Heat(null, null, false);
    private static final Predicate<BlockState> HOT = Heat::hot;
    private final BlockView level;
    private final Sections sections;
    private Heat(BlockView level, Sections sections, boolean ultraWarm) {
        super(ultraWarm);
        this.level = level;
        this.sections = sections;
    }

    public static Heat of(BlockView level) {
        World live;
        if (level instanceof Snapshot) {
            Snapshot snapshot = (Snapshot)level;
            return new Heat(level, snapshot::section, snapshot.ultraWarm());
        }
        if (level instanceof World && !(live = (World)level).isClient()) {
            return new Heat(level, (x, y, z) -> Heat.section(live, x, y, z), live.getDimension().isUltrawarm());
        }
        return NONE;
    }

    private static ChunkSection section(World level, int sectionX, int sectionY, int sectionZ) {
        WorldChunk full = level.getChunkManager().getWorldChunk(sectionX, sectionZ);
        if (full == null) {
            return null;
        }
        ChunkSection[] all = full.getSectionArray();
        int index = sectionY;
        if (index < 0 || index >= all.length) {
            return null;
        }
        ChunkSection section = all[index];
        return section == null || section.isEmpty() ? null : section;
    }

    private static boolean hot(BlockState state) {
        return state.getFluidState().isIn(FluidTags.LAVA) || state.isOf(Blocks.FIRE) || state.isOf(Blocks.SOUL_FIRE);
    }

    public int at(BlockPos pos) {
        return sections == null ? COLD : heat(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public int body(BlockPos feet) {
        return Math.min(this.at(feet), this.at(feet.up()));
    }

    @Override
    public double toll(BlockPos feet, double walkCost) {
        return cost(body(feet), walkCost);
    }

    private final BlockPos.Mutable cursor = new BlockPos.Mutable();
    @Override boolean open(int x, int y, int z) {
        cursor.set(x, y, z);
        return level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty();
    }
    @Override long sectionKey(int x, int y, int z) { return ChunkSectionPos.asLong(x, y, z); }
    @Override int x(long pos) { return BlockPos.unpackLongX(pos); }
    @Override int y(long pos) { return BlockPos.unpackLongY(pos); }
    @Override int z(long pos) { return BlockPos.unpackLongZ(pos); }
    @Override long packed(BlockPos pos) { return pos.asLong(); }
    @Override BlockPos below(BlockPos pos) { return pos.down(); }
    @Override Iterable<Direction> horizontal() { return Direction.Type.HORIZONTAL; }
    @Override BlockPos relative(BlockPos pos, Direction dir) { return pos.offset(dir); }

    @Override
    long[] sources(int sectionX, int sectionY, int sectionZ) {
        long key = sectionKey(sectionX, sectionY, sectionZ);
        long[] known = sources.get(key);
        if (known != null) return known;
        ChunkSection data = sections.at(sectionX, sectionY, sectionZ);
        if (data == null || !data.hasAny(HOT)) return collect(key, sectionX, sectionY, sectionZ, null);
        return collect(key, sectionX, sectionY, sectionZ, new Section<BlockPos>() {
            private final BlockPos.Mutable cursor = new BlockPos.Mutable();
            private FluidState fluid;

            @Override boolean hot(int x, int y, int z) {
                BlockState state = data.getBlockState(x, y, z);
                if (!Heat.hot(state)) return false;
                fluid = state.getFluidState();
                return true;
            }

            @Override BlockPos position(int x, int y, int z) { return cursor.set(x, y, z); }
            @Override boolean lava() { return fluid.isIn(FluidTags.LAVA); }
            @Override boolean buried(BlockPos pos) { return Heat.this.buried(pos); }
            @Override Flow<BlockPos> flow(BlockPos pos) {
                return new Flow<>(pos.toImmutable(), fluid.isStill() ? 8 : fluid.getLevel(), fluid.isStill());
            }
        });
    }

    private boolean buried(BlockPos cell) {
        for (Direction side : Direction.values()) {
            if (this.level.getFluidState(cell.offset(side)).isIn(FluidTags.LAVA)) continue;
            return false;
        }
        return true;
    }

    @Override boolean holds(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        if (!state.getFluidState().isEmpty()) {
            return false;
        }
        return state.canBucketPlace((Fluid)Fluids.LAVA);
    }

    @FunctionalInterface
    private static interface Sections {
        public ChunkSection at(int var1, int var2, int var3);
    }
}

