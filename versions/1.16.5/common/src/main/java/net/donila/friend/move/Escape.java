/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.move;

import java.util.List;
import java.util.Set;
import net.donila.friend.move.Carved;
import net.donila.friend.move.Hazard;
import net.donila.friend.move.Heat;
import net.donila.friend.move.Move;
import net.donila.friend.move.Moves;
import net.donila.friend.move.Route;
import net.donila.friend.move.Router;
import net.donila.friend.move.Terrain;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.FluidState;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

public final class Escape extends EscapeSearch<BlockView, BlockPos> {
    private static final Escape SEARCH = new Escape();
    private Escape() {
    }

    public static Route find(BlockView level, BlockPos start, Moves.Body body, Heat heat) {
        return Escape.find(level, start, body, heat, 5);
    }

    public static Route find(BlockView level, BlockPos start, Moves.Body body, Hazard heat, int enough) {
        return Escape.find(level, start, body, heat, enough, RADIUS, NODES);
    }

    public static Route find(BlockView level, BlockPos start, Moves.Body body, Hazard heat, int enough, int radius, int cell2) {
        return Escape.find(level, start, body, heat, enough, radius, cell2, Set.of());
    }

    public static Hazard danger(final BlockView level) {
        return new Hazard(){

            @Override
            public int body(BlockPos feet) {
                if (Terrain.painStands(level, feet)) {
                    return 0;
                }
                return Terrain.byThorns(level, feet) ? 1 : 2;
            }

            @Override
            public double toll(BlockPos feet, double walkCost) {
                return damageCost(body(feet), walkCost);
            }
        };
    }

    public static Route find(BlockView level, BlockPos start, Moves.Body body, Hazard heat, int enough, int radius, int cell2, Set<Router.Leap> cannot) {
        return SEARCH.search(level, start, body, heat, enough, radius, cell2, cannot);
    }

    BlockPos above(BlockPos p) { return p.up(); }
    BlockPos frozen(BlockPos p) { return p.toImmutable(); }
    Iterable<BlockPos> area(BlockPos p) {
        return BlockPos.iterate(p.add(-3, -1, -3), p.add(3, 2, 3));
    }

    private boolean fire(BlockView level, BlockPos p) {
        return level.getBlockState(p).isOf(Blocks.FIRE) || level.getBlockState(p).isOf(Blocks.SOUL_FIRE);
    }

    boolean burning(BlockView level, BlockPos p) {
        return Terrain.burning(level, p) || fire(level, p) || Terrain.litCampfire(level.getBlockState(p));
    }

    boolean flowsOrBurns(BlockView level, BlockPos p) {
        FluidState fluid = level.getFluidState(p);
        return fluid.isIn(FluidTags.LAVA) && !fluid.isStill() || fire(level, p);
    }

    boolean wounded(BlockView level, BlockPos p) { return Terrain.wounded(level, p); }
    BlockView carve(BlockView level, Set<BlockPos> cells) { return new Carved(level, cells); }
    void steps(BlockView level, BlockPos p, Moves.Body body, List<Move> moves) { Moves.from(level, p, body, moves); }
    int safety(Hazard hazard, BlockPos p) { return hazard.body(p); }
    BlockPos destination(Move move) { return move.to(); }
    boolean within(BlockPos start, BlockPos end, int radius) { return start.isWithinDistance(end, radius); }
}
