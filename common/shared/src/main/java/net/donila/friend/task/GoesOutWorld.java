package net.donila.friend.task;

import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

abstract class GoesOutWorld implements Task {
    BlockPos whereTo;
    BlockPos found2;
    static final WaterSearch<BlockPos, Level> SEARCH = new WaterSearch<BlockPos, Level>() {
        boolean wet(Level level, BlockPos pos) { return Terrain.wet(level, pos); }
        boolean raining(Level level, BlockPos pos) { return level.isRainingAt(pos.above()); }
        BlockPos offset(BlockPos pos, int x, int z) { return pos.offset(x, 0, z); }
        boolean clear(Level level, BlockPos pos) { return free(level, pos); }
        BlockPos stand(Level level, BlockPos pos, double height) { return next(level, pos, height); }
    };
    static boolean free(Level world3, BlockPos cell) {
        return Terrain.passable(world3, cell) && Terrain.passable(world3, cell.above());
    }

    static BlockPos next(Level world3, BlockPos cell, double growth) {
        if (fit(world3, cell, growth)) {
            return cell;
        }

        if (Terrain.passable(world3, cell.above(2)) && fit(world3, cell.above(), growth)) {
            return cell.above();
        }

        if (!Terrain.passable(world3, cell)) {
            return null;
        }

        for (int down = 1; down <= 3; down++) {
            BlockPos lower = cell.below(down);
            if (fit(world3, lower, growth)) {
                return lower;
            }

            if (!Terrain.passable(world3, lower)) {
                return null;
            }
        }

        return null;
    }

    static boolean fit(Level world3, BlockPos feet, double growth) {
        return Terrain.wet(world3, feet) && Terrain.passable(world3, feet.above()) || Terrain.standable(world3, feet, growth);
    }
}
