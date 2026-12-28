/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Set;
import net.donila.friend.diary.Where;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Terrain;
import net.donila.friend.task.OwnMine;
import net.donila.friend.task.Cramped;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

final class Outing extends BranchWalk<BlockPos> {
    Outing(BlockPos window, int tick) { super(window.toImmutable(), tick); }
    double distance(BlockPos a, BlockPos b) { return ErrandWorld.distanceSquared(a, b); }

    static BlockPos far2(ServerWorld world, BoryaEntity who, OwnMine sh, BlockPos start, Set<BlockPos> visited, boolean began) {
        Heat heat = Heat.of(world);
        double height = ErrandWorld.height(who);
        return explore(start.toImmutable(), visited, began, new Grid<BlockPos>() {
            public boolean unexplored(BlockPos p) {
                return !sh.place3(p) && !sh.wasThere(p, CRUMBS) && !sh.dangerousNearest(p, 12.0)
                    && !nearbyWithMine(sh, p) && Where.underGround(world, p);
            }
            public BlockPos offset(BlockPos p, int x, int y, int z) { return p.add(x, y, z); }
            public boolean walkable(BlockPos from, BlockPos to, int dy) {
                return world.canSetBlock(to) && gettingUp(world, heat, from, to, dy, height);
            }
        });
    }

    private static boolean gettingUp(ServerWorld world3, Heat heat, BlockPos here, BlockPos thereTo, int dy, double growth) {
        if (!(Terrain.standable((BlockView)world3, thereTo, growth) && world3.getFluidState(thereTo).isEmpty() && world3.getFluidState(thereTo.up()).isEmpty())) {
            return false;
        }
        BlockPos aboveHead = dy > 0 ? here.up(2) : (dy < 0 ? thereTo.up(2) : null);
        if (aboveHead != null && !world3.getBlockState(aboveHead).getCollisionShape((BlockView)world3, aboveHead).isEmpty()) {
            return false;
        }
        return heat.body(thereTo) > 3 && !Cramped.underStalactite((World)world3, thereTo);
    }

    private static boolean nearbyWithMine(OwnMine sh, BlockPos where) {
        for (BlockPos toward : BlockPos.iterate((BlockPos)where.add(-2, -1, -2), (BlockPos)where.add(2, 1, 2))) {
            if (!sh.place3(toward)) continue;
            return true;
        }
        return false;
    }
}

