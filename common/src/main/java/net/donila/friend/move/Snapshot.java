package net.donila.friend.move;

import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.FluidState;

public final class Snapshot implements BlockGetter {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState UNKNOWN = Blocks.BARRIER.defaultBlockState();
    private static final java.util.Map<Level, RouteColumns.TickCache<Column>> CACHES = new java.util.WeakHashMap<>();

    public static void clearCopies() {
        for (RouteColumns.TickCache<Column> cache : CACHES.values()) cache.clear();
    }

    private final RouteColumns<Level, Column> chunks;
    private final int minY;
    private final int height;
    private final boolean ultraWarm;
    private int unknown;

    private Snapshot(RouteColumns<Level, Column> chunks, int minY, int height, boolean ultraWarm) {
        this.chunks = chunks;
        this.minY = minY;
        this.height = height;
        this.ultraWarm = ultraWarm;
    }

    public boolean ultraWarm() {
        return this.ultraWarm;
    }

    public PalettedContainer<BlockState> section(int x, int y, int z) {
        Column column = chunks.get(x, z);
        int index = y - (minY >> 4);
        return column == null || index < 0 || index >= column.sections.length ? null : column.sections[index];
    }

    public static Snapshot around(Level level, BlockPos centre, int radius) {
        RouteColumns<Level, Column> columns = new RouteColumns<>(level, level.getServer(),
            centre.getX(), centre.getZ(), radius,
            CACHES.computeIfAbsent(level, ignored -> new RouteColumns.TickCache<>()), Snapshot::capture);
        return new Snapshot(columns, level.getMinBuildHeight(), level.getHeight(), level.dimensionType().ultraWarm());
    }

    void cancel() {
        chunks.cancel();
    }

    private static Column capture(Level level, int x, int z) {
        LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
        return chunk == null ? null : new Column(chunk);
    }

    private static final class Column {
        final PalettedContainer<BlockState>[] sections;
        final int[] tops = new int[256];

        @SuppressWarnings("unchecked")
        Column(LevelChunk chunk) {
            LevelChunkSection[] source = chunk.getSections();
            sections = (PalettedContainer<BlockState>[]) new PalettedContainer<?>[source.length];
            for (int i = 0; i < source.length; i++) {
                LevelChunkSection section = source[i];
                if (section != null && !section.hasOnlyAir()) sections[i] = section.getStates().copy();
            }
            for (int i = 0; i < tops.length; i++) {
                tops[i] = chunk.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, i & 15, i >> 4) + 1;
            }
        }
    }

    public int unknown() {
        return this.unknown;
    }

    public int size() {
        return this.chunks.size();
    }

    public BlockState getBlockState(BlockPos pos) {
        int y = pos.getY();
        if (y < minY || y >= minY + height) return AIR;
        Column column = chunks.get(pos.getX() >> 4, pos.getZ() >> 4);
        if (column == null) {
            unknown++;
            return UNKNOWN;
        }
        PalettedContainer<BlockState> section = column.sections[(y - minY) >> 4];
        return section == null ? AIR : section.get(pos.getX() & 15, y & 15, pos.getZ() & 15);
    }

    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    public int getMinBuildHeight() {
        return this.minY;
    }

    public int getHeight() {
        return this.height;
    }

    public int top(int x, int z) {
        Column column = chunks.get(x >> 4, z >> 4);
        return column == null ? Integer.MIN_VALUE : column.tops[(z & 15) * 16 + (x & 15)];
    }
}
