package net.donila.friend.task;

import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

final class Road extends RoadProbe<Level, BlockPos> {
    private static final Road ROAD = new Road();
    private Road() {}

    static Answer askedQuestion(BoryaEntity who, Player you) {
        Level world = ErrandWorld.level(who);
        double height = ErrandWorld.height(who);
        return ROAD.check(world, Terrain.footing(world, ErrandWorld.block(you), height),
            Terrain.footing(world, ErrandWorld.block(who), height), height);
    }

    static Result goAround(Level world, BlockPos from, double height, int[] step, int bound,
                            boolean water, Predicate<BlockPos> may, Predicate<BlockPos> goal) {
        return ROAD.probe(world, from, height, step, bound, water, may, goal);
    }

    Spots.Columns columns(Level world) { return Spots.of(world); }
    BlockPos offset(BlockPos pos, int x, int y, int z) { return pos.offset(x, y, z); }
    int x(BlockPos pos) { return pos.getX(); }
    int y(BlockPos pos) { return pos.getY(); }
    int z(BlockPos pos) { return pos.getZ(); }
    boolean standable(Level world, BlockPos pos, double height) { return Terrain.standable(world, pos, height); }
    boolean climbable(Level world, BlockPos pos) { return Terrain.climbable(world, pos); }

    boolean fits(Level world3, BlockPos where, double growth, boolean water) {
        BlockState there2 = world3.getBlockState(where);
        return !water && Terrain.wet(there2) ? false : Terrain.standable(world3, where, growth, there2) || Terrain.shutGate(world3, where);
    }

    enum Result {
        STEPPED_TO,
        CLOSES,
        OPENS;
    }

    enum Answer {
        NO,
        EXISTS,
        NOT_UNDERSTAND;
    }
}
