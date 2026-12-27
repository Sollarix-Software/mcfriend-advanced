/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.move;

import net.donila.friend.shim.SectionCopy;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.ChunkSection;
import net.minecraft.world.chunk.WorldChunk;

public final class Snapshot
implements BlockView {
    private static final BlockState AIR = Blocks.AIR.getDefaultState();
    private static final BlockState UNKNOWN = Blocks.BARRIER.getDefaultState();
    private static final java.util.Map<World, RouteColumns.TickCache<Column>> CACHES = new java.util.WeakHashMap<>();

    public static void clearCopies() {
        for (RouteColumns.TickCache<Column> cache : CACHES.values()) cache.clear();
    }

    private final RouteColumns<World, Column> chunks;
    private final int minY;
    private final int height;
    private final boolean ultraWarm;
    private int unknown;

    private Snapshot(RouteColumns<World, Column> chunks, int minY, int height, boolean ultraWarm) {
        this.chunks = chunks;
        this.minY = minY;
        this.height = height;
        this.ultraWarm = ultraWarm;
    }

    public boolean ultraWarm() {
        return this.ultraWarm;
    }

    public ChunkSection section(int x, int y, int z) {
        Column column = chunks.get(x, z);
        int index = y - (minY >> 4);
        return column == null || index < 0 || index >= column.sections.length ? null : column.sections[index];
    }

    public static Snapshot around(World level, BlockPos centre, int radius) {
        RouteColumns<World, Column> columns = new RouteColumns<>(level, level.getServer(),
            centre.getX(), centre.getZ(), radius,
            CACHES.computeIfAbsent(level, ignored -> new RouteColumns.TickCache<>()), Snapshot::capture);
        return new Snapshot(columns, 0, level.getHeight(), level.getDimension().isUltrawarm());
    }

    void cancel() {
        chunks.cancel();
    }

    private static Column capture(World level, int x, int z) {
        WorldChunk chunk = level.getChunkManager().getWorldChunk(x, z);
        return chunk == null ? null : new Column(chunk);
    }

    private static final class Column {
        final ChunkSection[] sections;
        final int[] tops = new int[256];

        Column(WorldChunk chunk) {
            ChunkSection[] source = chunk.getSectionArray();
            sections = new ChunkSection[source.length];
            for (int i = 0; i < source.length; i++) {
                ChunkSection section = source[i];
                if (section != null && !section.isEmpty()) sections[i] = SectionCopy.copy(section);
            }
            for (int i = 0; i < tops.length; i++) {
                tops[i] = chunk.sampleHeightmap(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, i & 15, i >> 4) + 1;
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
        ChunkSection section = column.sections[(y - minY) >> 4];
        return section == null ? AIR : section.getBlockState(pos.getX() & 15, y & 15, pos.getZ() & 15);
    }

    public FluidState getFluidState(BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    public BlockEntity getBlockEntity(BlockPos pos) {
        return null;
    }

    public int getBottomY() {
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
