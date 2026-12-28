package net.donila.friend.task;

import net.donila.friend.platform.GameCompat;
import java.util.function.Predicate;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Spots extends StandingSpots<BlockGetter, BlockPos> {
    private static final Spots SEARCH = new Spots();
    private Spots() {}

    public static Spots.Columns of(Level level) {
        return (x, z) -> level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null;
    }

    static BlockPos wander(BlockGetter level, Columns columns, Entity who, Vec3 player, double least, double most, double room, int tries, int span) {
        return SEARCH.wanderFrom(level, columns, who.getX(), who.blockPosition().getY(), who.getZ(), who.getBbHeight(),
            player.x, player.y, player.z, least, most, room, tries, span, GameCompat.random(who)::nextDouble);
    }

    public static BlockPos near(BlockGetter level, Columns columns, BlockPos centre, int inner, int outer, int down, int up, BlockPos from, double height) {
        return near(level, columns, centre, inner, outer, down, up, from, height, spot -> true);
    }

    public static BlockPos near(BlockGetter level, Columns columns, BlockPos centre, int inner, int outer, int down, int up, BlockPos from, double height, Predicate<BlockPos> fit) {
        return SEARCH.nearest(level, columns, centre, inner, outer, down, up, from, height, fit);
    }

    static BlockPos aside(BlockGetter level, Columns columns, Entity who) {
        BlockPos here = who.blockPosition();
        BlockState under = level.getBlockState(here);
        if (Terrain.wet(under) || Terrain.climbable(under)) return null;
        return SEARCH.asideFrom(level, columns, here, Terrain.footHeight(level, here, under),
            who.getBbHeight(), GameCompat.random(who)::nextInt);
    }

    public static BlockPos ground(BlockGetter level, int x, int z, int aroundY, int down, int up, double height) {
        return SEARCH.floorAt(level, x, z, aroundY, down, up, height);
    }

    BlockPos pos(int x, int y, int z) { return new BlockPos(x, y, z); }
    int x(BlockPos pos) { return pos.getX(); }
    int y(BlockPos pos) { return pos.getY(); }
    int z(BlockPos pos) { return pos.getZ(); }
    double distance(BlockPos p, BlockPos from) { return p.distSqr(from); }
    boolean inBounds(BlockGetter level, int y) { return !level.isOutsideBuildHeight(y); }
    boolean stands(BlockGetter level, BlockPos p, double height) {
        BlockState state = level.getBlockState(p);
        return !Terrain.wet(state) && !Terrain.climbable(state) && Terrain.standable(level, p, height, state);
    }
    boolean even(BlockGetter level, BlockPos cell, double floor, double height) {
        BlockState state = level.getBlockState(cell);
        return !Terrain.wet(state) && !Terrain.climbable(state) && !Terrain.openableGate(state)
            && !Terrain.plate(state) && !(state.getBlock() instanceof DoorBlock) && !Terrain.byThorns(level, cell)
            && Terrain.standable(level, cell, height, state) && Math.abs(Terrain.footHeight(level, cell, state) - floor) < 0.01;
    }

    @FunctionalInterface
    public interface Columns {
        boolean loaded(int var1, int var2);
    }
}
