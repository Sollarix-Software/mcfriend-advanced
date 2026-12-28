package net.donila.friend.move;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Plane;
import net.minecraft.core.SectionPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

public final class Heat extends HeatMap<BlockPos, Direction> implements Hazard {
    public static final Heat NONE = new Heat(null, null, false);
    private static final Predicate<BlockState> HOT = Heat::hot;
    private final BlockGetter level;
    private final Heat.Sections sections;
    private Heat(BlockGetter level, Heat.Sections sections, boolean ultraWarm) {
        super(ultraWarm);
        this.level = level;
        this.sections = sections;
    }

    public static Heat of(BlockGetter level) {
        if (level instanceof Snapshot snapshot) {
            return new Heat(level, snapshot::section, snapshot.ultraWarm());
        } else {
            return level instanceof Level live && !live.isClientSide()
                ? new Heat(level, (x, y, z) -> section(live, x, y, z), live.dimensionType().ultraWarm())
                : NONE;
        }
    }

    private static PalettedContainer<BlockState> section(Level level, int sectionX, int sectionY, int sectionZ) {
        LevelChunk full = level.getChunkSource().getChunkNow(sectionX, sectionZ);
        if (full == null) {
            return null;
        } else {
            LevelChunkSection[] all = full.getSections();
            int index = full.getSectionIndexFromSectionY(sectionY);
            if (index >= 0 && index < all.length) {
                LevelChunkSection section = all[index];
                return section != null && !section.hasOnlyAir() ? section.getStates() : null;
            } else {
                return null;
            }
        }
    }

    private static boolean hot(BlockState state) {
        return state.getFluidState().is(FluidTags.LAVA) || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE);
    }

    public int at(BlockPos pos) {
        return sections == null ? COLD : heat(pos.getX(), pos.getY(), pos.getZ());
    }

    @Override
    public int body(BlockPos feet) {
        return Math.min(this.at(feet), this.at(feet.above()));
    }

    @Override
    public double toll(BlockPos feet, double walkCost) {
        return cost(body(feet), walkCost);
    }

    private final MutableBlockPos cursor = new MutableBlockPos();
    @Override boolean open(int x, int y, int z) {
        cursor.set(x, y, z);
        return level.getBlockState(cursor).getCollisionShape(level, cursor).isEmpty();
    }
    @Override long sectionKey(int x, int y, int z) { return SectionPos.asLong(x, y, z); }
    @Override int x(long pos) { return BlockPos.getX(pos); }
    @Override int y(long pos) { return BlockPos.getY(pos); }
    @Override int z(long pos) { return BlockPos.getZ(pos); }
    @Override long packed(BlockPos pos) { return pos.asLong(); }
    @Override BlockPos below(BlockPos pos) { return pos.below(); }
    @Override Iterable<Direction> horizontal() { return Direction.Plane.HORIZONTAL; }
    @Override BlockPos relative(BlockPos pos, Direction dir) { return pos.relative(dir); }

    @Override
    long[] sources(int sectionX, int sectionY, int sectionZ) {
        long key = sectionKey(sectionX, sectionY, sectionZ);
        long[] known = sources.get(key);
        if (known != null) return known;
        PalettedContainer<BlockState> data = sections.at(sectionX, sectionY, sectionZ);
        if (data == null || !data.maybeHas(HOT)) return collect(key, sectionX, sectionY, sectionZ, null);
        return collect(key, sectionX, sectionY, sectionZ, new Section<BlockPos>() {
            private final MutableBlockPos cursor = new MutableBlockPos();
            private FluidState fluid;

            @Override boolean hot(int x, int y, int z) {
                BlockState state = data.get(x, y, z);
                if (!Heat.hot(state)) return false;
                fluid = state.getFluidState();
                return true;
            }

            @Override BlockPos position(int x, int y, int z) { return cursor.set(x, y, z); }
            @Override boolean lava() { return fluid.is(FluidTags.LAVA); }
            @Override boolean buried(BlockPos pos) { return Heat.this.buried(pos); }
            @Override Flow<BlockPos> flow(BlockPos pos) {
                return new Flow<>(pos.immutable(), fluid.isSource() ? 8 : fluid.getAmount(), fluid.isSource());
            }
        });
    }

    private boolean buried(BlockPos cell) {
        for (Direction side : Direction.values()) {
            if (!this.level.getFluidState(cell.relative(side)).is(FluidTags.LAVA)) {
                return false;
            }
        }

        return true;
    }

    @Override boolean holds(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        return !state.getFluidState().isEmpty() ? false : state.canBeReplaced(Fluids.LAVA);
    }

    @FunctionalInterface
    private interface Sections {
        PalettedContainer<BlockState> at(int var1, int var2, int var3);
    }
}
