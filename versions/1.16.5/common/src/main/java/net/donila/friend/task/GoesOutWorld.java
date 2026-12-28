package net.donila.friend.task;

import net.donila.friend.move.Terrain;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

abstract class GoesOutWorld implements Task {
    BlockPos whereTo;
    BlockPos found2;
    static final WaterSearch<BlockPos, World> SEARCH = new WaterSearch<BlockPos, World>() {
        boolean wet(World level, BlockPos pos) { return Terrain.wet(level, pos); }
        boolean raining(World level, BlockPos pos) { return level.hasRain(pos.up()); }
        BlockPos offset(BlockPos pos, int x, int z) { return pos.add(x, 0, z); }
        boolean clear(World level, BlockPos pos) { return free(level, pos); }
        BlockPos stand(World level, BlockPos pos, double height) { return next(level, pos, height); }
    };
    static boolean free(World world3, BlockPos cell) {
        return Terrain.passable((BlockView)world3, cell) && Terrain.passable((BlockView)world3, cell.up());
    }

    static BlockPos next(World world3, BlockPos cell, double growth) {
        if (GoesOutWorld.fit(world3, cell, growth)) {
            return cell;
        }
        if (Terrain.passable((BlockView)world3, cell.up(2)) && GoesOutWorld.fit(world3, cell.up(), growth)) {
            return cell.up();
        }
        if (!Terrain.passable((BlockView)world3, cell)) {
            return null;
        }
        for (int down = 1; down <= 3; ++down) {
            BlockPos lower = cell.down(down);
            if (GoesOutWorld.fit(world3, lower, growth)) {
                return lower;
            }
            if (Terrain.passable((BlockView)world3, lower)) continue;
            return null;
        }
        return null;
    }

    static boolean fit(World world3, BlockPos feet, double growth) {
        return Terrain.wet((BlockView)world3, feet) && Terrain.passable((BlockView)world3, feet.up()) || Terrain.standable((BlockView)world3, feet, growth);
    }
}
