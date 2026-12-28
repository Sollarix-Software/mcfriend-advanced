package net.donila.friend.move;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;

public final class Escape extends EscapeSearch<BlockGetter, BlockPos> {
    private static final Escape SEARCH = new Escape();
    private Escape() {
    }

    public static Route find(BlockGetter level, BlockPos start, Moves.Body body, Heat heat) {
        return find(level, start, body, heat, 5);
    }

    public static Route find(BlockGetter level, BlockPos start, Moves.Body body, Hazard heat, int enough) {
        return find(level, start, body, heat, enough, RADIUS, NODES);
    }

    public static Route find(BlockGetter level, BlockPos start, Moves.Body body, Hazard heat, int enough, int radius, int cell2) {
        return find(level, start, body, heat, enough, radius, cell2, Set.of());
    }

    public static Hazard danger(BlockGetter level) {
        return new Hazard() {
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

    public static Route find(BlockGetter level, BlockPos start, Moves.Body body, Hazard heat, int enough, int radius, int cell2, Set<Router.Leap> cannot) {
        return SEARCH.search(level, start, body, heat, enough, radius, cell2, cannot);
    }

    BlockPos above(BlockPos p) { return p.above(); }
    BlockPos frozen(BlockPos p) { return p.immutable(); }
    Iterable<BlockPos> area(BlockPos p) {
        return BlockPos.betweenClosed(p.offset(-3, -1, -3), p.offset(3, 2, 3));
    }

    private boolean fire(BlockGetter level, BlockPos p) {
        return level.getBlockState(p).is(Blocks.FIRE) || level.getBlockState(p).is(Blocks.SOUL_FIRE);
    }

    boolean burning(BlockGetter level, BlockPos p) {
        return Terrain.burning(level, p) || fire(level, p) || Terrain.litCampfire(level.getBlockState(p));
    }

    boolean flowsOrBurns(BlockGetter level, BlockPos p) {
        FluidState fluid = level.getFluidState(p);
        return fluid.is(FluidTags.LAVA) && !fluid.isSource() || fire(level, p);
    }

    boolean wounded(BlockGetter level, BlockPos p) { return Terrain.wounded(level, p); }
    BlockGetter carve(BlockGetter level, Set<BlockPos> cells) { return new Carved(level, cells); }
    void steps(BlockGetter level, BlockPos p, Moves.Body body, List<Move> moves) { Moves.from(level, p, body, moves); }
    int safety(Hazard hazard, BlockPos p) { return hazard.body(p); }
    BlockPos destination(Move move) { return move.to(); }
    boolean within(BlockPos start, BlockPos end, int radius) { return start.closerThan(end, radius); }
}
