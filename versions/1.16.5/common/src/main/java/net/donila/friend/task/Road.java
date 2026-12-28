/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.Spots;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

final class Road extends RoadProbe<World, BlockPos> {
    private static final Road ROAD = new Road();
    private Road() {}

    static Answer askedQuestion(BoryaEntity who, PlayerEntity you) {
        World world = ErrandWorld.level(who);
        double height = ErrandWorld.height(who);
        return ROAD.check(world, Terrain.footing(world, ErrandWorld.block(you), height),
            Terrain.footing(world, ErrandWorld.block(who), height), height);
    }

    static Result goAround(World world, BlockPos from, double height, int[] step, int bound,
                            boolean water, Predicate<BlockPos> may, Predicate<BlockPos> goal) {
        return ROAD.probe(world, from, height, step, bound, water, may, goal);
    }

    Spots.Columns columns(World world) { return Spots.of(world); }
    BlockPos offset(BlockPos pos, int x, int y, int z) { return pos.add(x, y, z); }
    int x(BlockPos pos) { return pos.getX(); }
    int y(BlockPos pos) { return pos.getY(); }
    int z(BlockPos pos) { return pos.getZ(); }
    boolean standable(World world, BlockPos pos, double height) { return Terrain.standable(world, pos, height); }
    boolean climbable(World world, BlockPos pos) { return Terrain.climbable(world, pos); }

    boolean fits(World world3, BlockPos where, double growth, boolean water) {
        BlockState there2 = world3.getBlockState(where);
        if (!water && Terrain.wet(there2)) {
            return false;
        }
        return Terrain.standable((BlockView)world3, where, growth, there2) || Terrain.shutGate((BlockView)world3, where);
    }

    static enum Answer {
        NO,
        EXISTS,
        NOT_UNDERSTAND;

    }

    static enum Result {
        STEPPED_TO,
        CLOSES,
        OPENS;

    }
}

