package net.donila.friend.move;

import net.donila.friend.platform.PositionText;

import java.util.List;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.BlockView;

public final class Router {
    public static final int FAR = 200;
    static final double ALONG_GROUND_FAR = 32.0;
    public static final int NEAREST = 30;

    private Router() {
    }

    public static Route find(BlockView level, BlockPos start, BlockPos goal, Moves.Body body) {
        return Router.find(level, start, goal, body, null);
    }

    public static Route find(BlockView level, BlockPos start, BlockPos goal, Moves.Body body, Watcher watcher) {
        Search search = Router.begin(level, start, goal, body, watcher);
        search.grind();
        return search.route();
    }

    public static Search begin(BlockView level, BlockPos start, BlockPos goal, Moves.Body body) {
        return Router.begin(level, start, goal, body, null);
    }

    public static Search begin(BlockView level, BlockPos start, BlockPos goal, Moves.Body body, Watcher watcher) {
        return new Search(level, start, goal, body, watcher);
    }

    private static boolean underwater(BlockView level, BlockPos feet) {
        return level.getFluidState(feet.up()).isIn(FluidTags.WATER);
    }

    private static Boolean opens(Snapshot snapshot, BlockView here, BlockPos pos) {
        int top = snapshot.top(pos.getX(), pos.getZ());
        if (top == Integer.MIN_VALUE) {
            return null;
        }
        return pos.getY() + (here.getFluidState(pos).isEmpty() ? 0 : 1) >= top;
    }

    public static interface Watcher {
        public void opened(BlockPos var1, double var2);
    }

    public static final class Search extends RoutePlanner<BlockPos, BlockView> {
        private final Watcher watcher;

        Search(BlockView level, BlockPos start, BlockPos goal, Moves.Body body, Watcher watcher) {
            super(level, start, goal, body, Heat.of(level),
                (p, q) -> Math.sqrt(p.getSquaredDistance(q)),
                (p, q) -> Math.hypot(p.getX() - q.getX(), p.getZ() - q.getZ()));
            this.watcher = watcher;
        }

        public Search avoid(Set<Leap> banned) {
            this.avoid = banned;
            return this;
        }

        public Search sticky(Set<BlockPos> cells, double off) {
            this.sticky = cells;
            this.stickyOff = off;
            return this;
        }

        public Search cap(int limit) {
            this.nodes = limit;
            return this;
        }

        public Search pull(double weight) {
            this.pull = weight;
            return this;
        }

        @Override
        protected String describe(BlockPos pos) {
            return PositionText.format(pos);
        }

        @Override
        protected void opened(BlockPos pos, double paid) {
            if (watcher != null) watcher.opened(pos, paid);
        }

        @Override int x(BlockPos pos) { return pos.getX(); }
        @Override int y(BlockPos pos) { return pos.getY(); }
        @Override int z(BlockPos pos) { return pos.getZ(); }
        @Override BlockPos cell(double x, int y, double z) { return new BlockPos(x, y, z); }
        @Override BlockPos offset(BlockPos pos, int dy) { return pos.up(dy); }
        @Override BlockPos immutable(BlockPos pos) { return pos.toImmutable(); }
        @Override BlockPos from(Move edge) { return edge.from(); }
        @Override BlockPos to(Move edge) { return edge.to(); }
        @Override List<BlockPos> breaks(Move edge) { return edge.breaks(); }
        @Override BlockPos placed(Move edge) { return Moves.placed(edge); }
        @Override List<BlockPos> shaftWalls(BlockView world, BlockPos pos) { return Moves.shaftWalls(world, pos); }
        @Override boolean solidOrWet(BlockView world, BlockPos pos) {
            return !world.getBlockState(pos).getCollisionShape(world, pos).isEmpty() || Terrain.wet(world, pos);
        }
        @Override boolean validEndpoint(BlockView world, BlockPos pos) {
            return !Terrain.climbable(level, pos) && !Router.underwater(world, pos);
        }
        @Override Boolean opens(BlockView world, BlockPos pos) {
            return Router.opens((Snapshot)level, world, pos);
        }
        @Override BlockView modified(Set<BlockPos> gone, Set<BlockPos> put, Set<BlockPos> dry) {
            BlockState brick = body.laying().state();
            return new Carved(level, gone, put, brick != null ? brick : Blocks.DIRT.getDefaultState(), dry);
        }
        @Override void findMoves(BlockView world, BlockPos pos, Moves.Body actor, List<Move> out) {
            Moves.from(world, pos, actor, out);
        }
        @Override void findBreaks(BlockView world, Move move, List<BlockPos> out) {
            Moves.broken(world, move.from(), move.to(), body.height(), body.width(), move.kind(), out);
        }
        @Override boolean standable(BlockView world, BlockPos pos) { return Terrain.standable(world, pos, body.height()); }
        @Override double heatCost(BlockPos pos) { return heat.toll(pos, body.walkCost()); }
        @Override double dangerCost(BlockPos pos) { return body.danger().toll(pos, body.walkCost()); }
        @Override int heatDistance(BlockPos pos) { return heat.body(pos); }
    }

    public record Leap(BlockPos from, BlockPos to) {
    }
}

