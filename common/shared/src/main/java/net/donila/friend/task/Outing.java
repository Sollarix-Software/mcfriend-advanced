package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

final class Outing extends BranchWalk<BlockPos> {
    Outing(BlockPos window, int tick) { super(window.immutable(), tick); }
    double distance(BlockPos a, BlockPos b) { return ErrandWorld.distanceSquared(a, b); }

    static BlockPos far2(ServerLevel world, BoryaEntity who, OwnMine sh, BlockPos start, Set<BlockPos> visited, boolean began) {
        Heat heat = Heat.of(world);
        double height = ErrandWorld.height(who);
        return explore(start.immutable(), visited, began, new Grid<BlockPos>() {
            public boolean unexplored(BlockPos p) {
                return !sh.place3(p) && !sh.wasThere(p, CRUMBS) && !sh.dangerousNearest(p, 12.0)
                    && !nearbyWithMine(sh, p) && Where.underGround(world, p);
            }
            public BlockPos offset(BlockPos p, int x, int y, int z) { return p.offset(x, y, z); }
            public boolean walkable(BlockPos from, BlockPos to, int dy) {
                return world.isLoaded(to) && gettingUp(world, heat, from, to, dy, height);
            }
        });
    }

    private static boolean gettingUp(ServerLevel world3, Heat heat, BlockPos here, BlockPos thereTo, int dy, double growth) {
        if (Terrain.standable(world3, thereTo, growth) && world3.getFluidState(thereTo).isEmpty() && world3.getFluidState(thereTo.above()).isEmpty()) {
            BlockPos aboveHead = dy > 0 ? here.above(2) : (dy < 0 ? thereTo.above(2) : null);
            return aboveHead != null && !world3.getBlockState(aboveHead).getCollisionShape(world3, aboveHead).isEmpty()
                ? false
                : heat.body(thereTo) > 3 && !Cramped.underStalactite(world3, thereTo);
        } else {
            return false;
        }
    }

    private static boolean nearbyWithMine(OwnMine sh, BlockPos where) {
        for (BlockPos toward : BlockPos.betweenClosed(where.offset(-2, -1, -2), where.offset(2, 1, 2))) {
            if (sh.place3(toward)) {
                return true;
            }
        }

        return false;
    }
}
