/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.move;

import java.util.concurrent.CompletableFuture;
import net.donila.friend.move.Terrain;
import net.minecraft.fluid.FluidState;
import net.minecraft.server.world.ServerChunkManager;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.gen.chunk.ChunkGenerator;

public final class Surface extends SurfaceSearch<ServerWorld> {
    private static final Surface SEARCH = new Surface();
    private Surface() {
    }

    public static Exit find(ServerWorld level, BlockPos from) {
        Exit near = Surface.near(level, from);
        return near != null ? near : Surface.fromMap(level, from);
    }

    public static Exit near(ServerWorld level, BlockPos from) {
        return SEARCH.nearby(level, from.getX(), from.getY(), from.getZ());
    }

    boolean loaded(ServerWorld level, int x, int z) { return level.getChunkManager().isChunkLoaded(x >> 4, z >> 4); }
    boolean dry(ServerWorld level, int x, int y, int z) { return level.getFluidState(new BlockPos(x, y, z)).isEmpty(); }
    boolean standingOutside(ServerWorld level, int x, int y, int z) {
        BlockPos feet = new BlockPos(x, y, z);
        return outside(level, feet) && Terrain.standable(level, feet, 1.9);
    }

    Exit exit(int x, int y, int z, String how) { return new Exit(new BlockPos(x, y, z), how); }
    int height(ServerWorld level, int x, int z) { return level.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, x, z); }

    boolean besideSource(ServerWorld level, int x, int y, int z) {
        BlockPos cell = new BlockPos(x, y, z);
        for (Direction side : Direction.Type.HORIZONTAL) {
            FluidState fluid = level.getFluidState(cell.offset(side));
            if (!fluid.isEmpty() && fluid.isStill()) return true;
        }
        return false;
    }

    public static CompletableFuture<Exit> farLater(ServerWorld level, BlockPos from) {
        BlockPos at = from.toImmutable();
        return CompletableFuture.supplyAsync(() -> Surface.fromMap(level, at), Util.getMainWorkerExecutor());
    }

    public static boolean outside(ServerWorld level, BlockPos feet) {
        if (!level.getFluidState(feet).isEmpty() || feet.getY() < level.getSeaLevel() - 1) {
            return false;
        }
        return feet.getY() >= level.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, feet.getX(), feet.getZ());
    }

    private static Exit fromMap(ServerWorld level, BlockPos from) {
        ServerChunkManager source = level.getChunkManager();
        ChunkGenerator generator = source.getChunkGenerator();
        return SEARCH.estimate(from.getX(), from.getZ(), level.getSeaLevel(),
            (x, z) -> generator.getHeight(x, z, Heightmap.Type.OCEAN_FLOOR_WG));
    }

    public record Exit(BlockPos feet, String how) {
    }
}

