package net.donila.friend.move;

import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class Router {
    public static final int FAR = 200;
    static final double ALONG_GROUND_FAR = 32.0;
    public static final int NEAREST = 30;

    private Router() {
    }

    public static Route find(BlockGetter level, BlockPos start, BlockPos goal, Moves.Body body) {
        return find(level, start, goal, body, null);
    }

    public static Route find(BlockGetter level, BlockPos start, BlockPos goal, Moves.Body body, Router.Watcher watcher) {
        Router.Search search = begin(level, start, goal, body, watcher);
        search.grind();
        return search.route();
    }

    public static Router.Search begin(BlockGetter level, BlockPos start, BlockPos goal, Moves.Body body) {
        return begin(level, start, goal, body, null);
    }

    public static Router.Search begin(BlockGetter level, BlockPos start, BlockPos goal, Moves.Body body, Router.Watcher watcher) {
        return new Router.Search(level, start, goal, body, watcher);
    }

    private static boolean underwater(BlockGetter level, BlockPos feet) {
        return level.getFluidState(feet.above()).is(FluidTags.WATER);
    }

    private static Boolean opens(Snapshot snapshot, BlockGetter here, BlockPos pos) {
        int top = snapshot.top(pos.getX(), pos.getZ());
        return top == Integer.MIN_VALUE ? null : pos.getY() + (here.getFluidState(pos).isEmpty() ? 0 : 1) >= top;
    }

    public record Leap(BlockPos from, BlockPos to) {
    }

    public static final class Search extends RoutePlanner<BlockPos, BlockGetter> {
        private final Watcher watcher;

        Search(BlockGetter level, BlockPos start, BlockPos goal, Moves.Body body, Router.Watcher watcher) {
            super(level, start, goal, body, Heat.of(level),
                (p, q) -> Math.sqrt(p.distSqr(q)),
                (p, q) -> Math.hypot(p.getX() - q.getX(), p.getZ() - q.getZ()));
            this.watcher = watcher;
        }

        public Router.Search avoid(Set<Router.Leap> banned) {
            this.avoid = banned;
            return this;
        }

        public Router.Search sticky(Set<BlockPos> cells, double off) {
            this.sticky = cells;
            this.stickyOff = off;
            return this;
        }

        public Router.Search cap(int limit) {
            this.nodes = limit;
            return this;
        }

        public Router.Search pull(double weight) {
            this.pull = weight;
            return this;
        }

        @Override
        protected String describe(BlockPos pos) {
            return pos.toShortString();
        }

        @Override
        protected void opened(BlockPos pos, double paid) {
            if (watcher != null) watcher.opened(pos, paid);
        }

        @Override int x(BlockPos pos) { return pos.getX(); }
        @Override int y(BlockPos pos) { return pos.getY(); }
        @Override int z(BlockPos pos) { return pos.getZ(); }
        @Override BlockPos cell(double x, int y, double z) { return BlockPos.containing(x, y, z); }
        @Override BlockPos offset(BlockPos pos, int dy) { return pos.above(dy); }
        @Override BlockPos immutable(BlockPos pos) { return pos.immutable(); }
        @Override BlockPos from(Move edge) { return edge.from(); }
        @Override BlockPos to(Move edge) { return edge.to(); }
        @Override List<BlockPos> breaks(Move edge) { return edge.breaks(); }
        @Override BlockPos placed(Move edge) { return Moves.placed(edge); }
        @Override List<BlockPos> shaftWalls(BlockGetter world, BlockPos pos) { return Moves.shaftWalls(world, pos); }
        @Override boolean solidOrWet(BlockGetter world, BlockPos pos) {
            return !world.getBlockState(pos).getCollisionShape(world, pos).isEmpty() || Terrain.wet(world, pos);
        }
        @Override boolean validEndpoint(BlockGetter world, BlockPos pos) {
            return !Terrain.climbable(level, pos) && !Router.underwater(world, pos);
        }
        @Override Boolean opens(BlockGetter world, BlockPos pos) {
            return Router.opens((Snapshot)level, world, pos);
        }
        @Override BlockGetter modified(Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) {
            BlockState brick = body.laying().state();
            return new Carved(level, gone, put, brick != null ? brick : Blocks.DIRT.defaultBlockState(), dry);
        }
        @Override void findMoves(BlockGetter world, BlockPos pos, Moves.Body actor, List<Move> out) {
            Moves.from(world, pos, actor, out);
        }
        @Override void findBreaks(BlockGetter world, Move move, List<BlockPos> out) {
            Moves.broken(world, move.from(), move.to(), body.height(), body.width(), move.kind(), out);
        }
        @Override boolean standable(BlockGetter world, BlockPos pos) { return Terrain.standable(world, pos, body.height()); }
        @Override double heatCost(BlockPos pos) { return heat.toll(pos, body.walkCost()); }
        @Override double dangerCost(BlockPos pos) { return body.danger().toll(pos, body.walkCost()); }
        @Override int heatDistance(BlockPos pos) { return heat.body(pos); }
    }

    public interface Watcher {
        void opened(BlockPos var1, double var2);
    }
}
