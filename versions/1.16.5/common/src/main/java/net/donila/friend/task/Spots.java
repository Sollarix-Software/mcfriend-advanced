/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.function.Predicate;
import net.donila.friend.move.Terrain;
import net.minecraft.block.BlockState;
import net.minecraft.block.DoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public final class Spots extends StandingSpots<BlockView, BlockPos> {
    private static final Spots SEARCH = new Spots();
    private Spots() {}

    public static Columns of(World level) {
        return (x, z) -> level.getChunkManager().getWorldChunk(x >> 4, z >> 4) != null;
    }

    static BlockPos wander(BlockView level, Columns columns, Entity who, Vec3d player, double least, double most, double room, int tries, int span) {
        return SEARCH.wanderFrom(level, columns, who.getX(), who.getBlockPos().getY(), who.getZ(), who.getHeight(),
            player.x, player.y, player.z, least, most, room, tries, span, who.getEntityWorld().random::nextDouble);
    }

    public static BlockPos near(BlockView level, Columns columns, BlockPos centre, int inner, int outer, int down, int up, BlockPos from, double height) {
        return near(level, columns, centre, inner, outer, down, up, from, height, spot -> true);
    }

    public static BlockPos near(BlockView level, Columns columns, BlockPos centre, int inner, int outer, int down, int up, BlockPos from, double height, Predicate<BlockPos> fit) {
        return SEARCH.nearest(level, columns, centre, inner, outer, down, up, from, height, fit);
    }

    static BlockPos aside(BlockView level, Columns columns, Entity who) {
        BlockPos here = who.getBlockPos();
        BlockState under = level.getBlockState(here);
        if (Terrain.wet(under) || Terrain.climbable(under)) return null;
        return SEARCH.asideFrom(level, columns, here, Terrain.footHeight(level, here, under),
            who.getHeight(), who.getEntityWorld().random::nextInt);
    }

    public static BlockPos ground(BlockView level, int x, int z, int aroundY, int down, int up, double height) {
        return SEARCH.floorAt(level, x, z, aroundY, down, up, height);
    }

    BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    int x(BlockPos pos) { return pos.getX(); }
    int y(BlockPos pos) { return pos.getY(); }
    int z(BlockPos pos) { return pos.getZ(); }
    double distance(BlockPos p, BlockPos from) { return p.getSquaredDistance(from); }
    boolean inBounds(BlockView level, int y) { return y >= 0 && y < level.getHeight(); }
    boolean stands(BlockView level, BlockPos p, double height) {
        BlockState state = level.getBlockState(p);
        return !Terrain.wet(state) && !Terrain.climbable(state) && Terrain.standable(level, p, height, state);
    }
    boolean even(BlockView level, BlockPos cell, double floor, double height) {
        BlockState state = level.getBlockState(cell);
        return !Terrain.wet(state) && !Terrain.climbable(state) && !Terrain.openableGate(state)
            && !Terrain.plate(state) && !(state.getBlock() instanceof DoorBlock) && !Terrain.byThorns(level, cell)
            && Terrain.standable(level, cell, height, state) && Math.abs(Terrain.footHeight(level, cell, state) - floor) < 0.01;
    }

    @FunctionalInterface
    public static interface Columns {
        public boolean loaded(int var1, int var2);
    }
}

