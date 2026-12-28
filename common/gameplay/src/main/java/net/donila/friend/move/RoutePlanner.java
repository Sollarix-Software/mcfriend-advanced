package net.donila.friend.move;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToDoubleBiFunction;

/** Evaluates routes against the terrain that each candidate path would leave behind.
 * P and W are the game's block position and read-only world view respectively. */
public abstract class RoutePlanner<P, W> extends PathSearch<P, Move> {
    protected final W level;
    protected final Moves.Body body;
    private final Map<P, Set<P>> carved = new HashMap<>();
    private final Map<P, Set<P>> laid = new HashMap<>();
    private final Map<P, Set<P>> drained = new HashMap<>();
    private final List<Move> moves = new ArrayList<>(12);
    private final List<P> cells = new ArrayList<>(4);
    private int radiusAlongTop = -2;
    protected Set<P> sticky = Set.of();
    protected double stickyOff = 1.0;
    protected Set<Router.Leap> avoid = Set.of();
    protected final Heat heat;
    private static final double LONG_LEAP = 2.5;
    private Moves.Body spent;

    RoutePlanner(W level, P start, P goal, Moves.Body body, Heat heat,
                 ToDoubleBiFunction<P, P> distance, ToDoubleBiFunction<P, P> horizontal) {
        super(start, goal, body.walkCost(), distance, horizontal);
        this.level = level;
        this.body = body;
        this.heat = heat;
        pending(Set.of(), Set.of(), Set.of());
    }

    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P cell(double x, int y, double z);
    abstract P offset(P p, int dy);
    abstract P immutable(P p);
    abstract P from(Move edge);
    abstract P to(Move edge);
    abstract P placed(Move edge);
    abstract List<P> breaks(Move edge);
    abstract List<P> shaftWalls(W world, P p);
    abstract boolean solidOrWet(W world, P p);
    abstract boolean validEndpoint(W world, P p);
    abstract Boolean opens(W world, P p);
    abstract W modified(Set<P> gone, Set<P> put, Set<P> dry);
    abstract void findMoves(W world, P p, Moves.Body actor, List<Move> out);
    abstract void findBreaks(W world, Move move, List<P> out);
    abstract boolean standable(W world, P p);
    abstract double heatCost(P p);
    abstract double dangerCost(P p);
    abstract int heatDistance(P p);

    final void configure(Set<P> preferred, Set<Router.Leap> banned, Set<P> gone, Set<P> put,
                         Set<P> dry, boolean aiming) {
        if (!gone.isEmpty() || !put.isEmpty() || !dry.isEmpty()) pending(gone, put, dry);
        if (!preferred.isEmpty()) {
            sticky = preferred;
            stickyOff = RouteWorker.STICKY;
        }
        if (!banned.isEmpty()) avoid = banned;
        if (aiming) nodes = RouteWorker.AIM_NODES;
    }

    public final void pending(Set<P> gone, Set<P> put) {
        pending(gone, put, Set.of());
    }

    public final void pending(Set<P> gone, Set<P> put, Set<P> dry) {
        carved.put(start, Set.copyOf(gone));
        laid.put(start, Set.copyOf(put));
        drained.put(start, Set.copyOf(dry));
    }

    private W view(Set<P> gone, Set<P> put, Set<P> dry) {
        return gone.isEmpty() && put.isEmpty() && dry.isEmpty() ? level : modified(gone, put, dry);
    }

    @Override
    protected final void expand(P pos, double paid) {
        Set<P> gone = carved.get(pos);
        Set<P> put = laid.get(pos);
        Set<P> dry = drained.get(pos);
        W here = view(gone, put, dry);
        if (validEndpoint(here, pos)) candidate(pos, paid, alongTop(here, pos));
        if (outsideRadius(pos)) return;

        Moves.Body actor = body;
        if (put.size() >= body.laying().stock()) {
            if (spent == null) spent = body.laying(Moves.Laying.NO);
            actor = spent;
        }
        moves.clear();
        findMoves(here, pos, actor, moves);
        for (Move move : moves) relax(here, gone, put, dry, move, paid);
    }

    private void relax(W here, Set<P> gone, Set<P> put, Set<P> dry, Move move, double paid) {
        P target = to(move);
        if (closed(target)) return;
        P origin = from(move);
        boolean airborne = move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP;
        boolean shaft = move.kind() == Move.Kind.DRY_SHAFT;
        if (body.laying().careful()) {
            if (placed(move) != null && heatDistance(target) <= 3) return;
            if (airborne && put.contains(offset(origin, -1))) return;
            if (move.kind() == Move.Kind.JUMP && deepGap(here, origin, target)) return;
        }
        if (!avoid.isEmpty() && avoid.contains(new Router.Leap(move.from(), move.to()))) return;
        double cost = paid + move.cost() * (sticky.contains(target) ? stickyOff : 1.0)
            + heatCost(target) + dangerCost(target) + (airborne ? overHeat(origin, target) : 0.0);
        if (!improves(target, cost)) return;

        List<P> broken;
        if (airborne || shaft) {
            broken = breaks(move);
        } else {
            cells.clear();
            findBreaks(here, move, cells);
            broken = cells;
        }
        // A modified set belongs to this branch alone. Siblings keep the parent's view.
        if (!broken.isEmpty()) {
            gone = new HashSet<>(gone);
            for (P block : broken) gone.add(immutable(block));
        }
        P brick = placed(move);
        if (brick != null || shaft) put = new HashSet<>(put);
        if (brick != null) put.add(immutable(brick));
        if (shaft) {
            put.addAll(shaftWalls(here, origin));
            dry = new HashSet<>(dry);
            dry.add(immutable(origin));
            dry.add(immutable(offset(origin, 1)));
        }
        if ((!gone.isEmpty() || !put.isEmpty() || !dry.isEmpty()) && !standable(view(gone, put, dry), target)) return;

        enqueue(target, move, cost);
        carved.put(target, gone);
        laid.put(target, put);
        drained.put(target, dry);
    }

    private boolean alongTop(W here, P pos) {
        if (!(level instanceof Snapshot)) return true;
        if (radiusAlongTop == -2) {
            radiusAlongTop = Boolean.FALSE.equals(opens(level, goal)) ? Router.NEAREST : Router.FAR;
        }
        long dx = x(pos) - x(goal);
        long dz = z(pos) - z(goal);
        return dx * dx + dz * dz <= (long)radiusAlongTop * radiusAlongTop || !Boolean.FALSE.equals(opens(here, pos));
    }

    private boolean sameColumn(P a, P b) {
        return x(a) == x(b) && z(a) == z(b);
    }

    private boolean deepGap(W here, P from, P to) {
        double dx = x(to) - x(from);
        double dz = z(to) - z(from);
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < LONG_LEAP) return false;
        int steps = (int)Math.ceil(length * 2.0);
        int height = Math.max(y(from), y(to));
        for (int i = 1; i < steps; i++) {
            double t = (double)i / steps;
            P block = cell(x(from) + 0.5 + dx * t, height, z(from) + 0.5 + dz * t);
            if (sameColumn(block, from) || sameColumn(block, to)) continue;
            boolean bottom = false;
            for (int d = 1; d <= 4 && !bottom; d++) bottom = solidOrWet(here, offset(block, -d));
            if (!bottom) return true;
        }
        return false;
    }

    private double overHeat(P from, P to) {
        double dx = x(to) - x(from);
        double dz = z(to) - z(from);
        int steps = (int)Math.ceil(Math.sqrt(dx * dx + dz * dz) * 2.0);
        int height = Math.max(y(from), y(to));
        P previous = from;
        double sum = 0;
        for (int i = 1; i < steps; i++) {
            double t = (double)i / steps;
            P block = cell(x(from) + 0.5 + dx * t, height, z(from) + 0.5 + dz * t);
            if (block.equals(previous) || block.equals(to) || sameColumn(block, from)) continue;
            previous = block;
            sum += heatCost(block);
        }
        return sum;
    }

    public final Route aiming() { return result(true); }
    public final Route route() { return result(false); }

    private Route result(boolean aiming) {
        if (start.equals(goal)) return Route.NONE;
        return new Route(path(aiming, this::from), reached(), visited(), exhausted(), clipped());
    }
}
