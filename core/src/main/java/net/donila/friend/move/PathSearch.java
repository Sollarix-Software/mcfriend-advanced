package net.donila.friend.move;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Function;
import java.util.function.ToDoubleBiFunction;

/** Incremental weighted A*. The game adapter expands terrain and supplies legal edges. */
public abstract class PathSearch<P, M> {
    private static final double[] GREED = {1.5, 2, 2.5, 3, 4, 5, 10};
    private static final class Step<P> {
        final P pos;
        final double estimate;

        Step(P pos, double estimate) {
            this.pos = pos;
            this.estimate = estimate;
        }
    }

    private static final class Candidates<P> {
        final List<P> ends = new ArrayList<>(Collections.<P>nCopies(GREED.length, null));
        final double[] scores = new double[GREED.length];
        P closest;
        double nearest = Double.MAX_VALUE;

        Candidates(P start) {
            closest = start;
            Arrays.fill(scores, Double.MAX_VALUE);
        }

        void consider(P pos, double distance, double paid, double left) {
            if (distance < nearest) {
                nearest = distance;
                closest = pos;
            }
            for (int i = 0; i < GREED.length; i++) {
                double score = paid + GREED[i] * left;
                if (score < scores[i]) {
                    scores[i] = score;
                    ends.set(i, pos);
                }
            }
        }
    }

    protected final P start, goal;
    protected int nodes = 10000;
    protected double pull = 1.0;
    private final double walkCost;
    private final ToDoubleBiFunction<P, P> distance;
    private final ToDoubleBiFunction<P, P> horizontal;
    private final boolean alongGround;
    private final Map<P, Double> best = new HashMap<>();
    private final Map<P, M> cameFrom = new HashMap<>();
    private final Set<P> done = new HashSet<>();
    private final PriorityQueue<Step<P>> queue = new PriorityQueue<>(Comparator.comparingDouble(step -> step.estimate));
    private final Candidates<P> surface, any;
    private boolean reached, over;
    private int clipped;

    protected PathSearch(P start, P goal, double walkCost,
                         ToDoubleBiFunction<P, P> distance, ToDoubleBiFunction<P, P> horizontal) {
        this.start = start;
        this.goal = goal;
        this.walkCost = walkCost;
        this.distance = distance;
        this.horizontal = horizontal;
        alongGround = horizontal.applyAsDouble(start, goal) > 32;
        surface = new Candidates<>(start);
        any = new Candidates<>(start);
        over = start.equals(goal);
        if (!over) {
            best.put(start, 0.0);
            queue.add(new Step<>(start, distance.applyAsDouble(start, goal) * walkCost));
        }
    }

    protected abstract void expand(P pos, double paid);
    protected abstract String describe(P pos);
    protected void opened(P pos, double paid) {}

    protected final boolean closed(P pos) { return done.contains(pos); }
    protected final boolean improves(P pos, double cost) { return cost < best.getOrDefault(pos, Double.POSITIVE_INFINITY); }

    protected final void enqueue(P pos, M move, double cost) {
        best.put(pos, cost);
        cameFrom.put(pos, move);
        queue.add(new Step<>(pos, cost + distance.applyAsDouble(pos, goal) * walkCost * pull));
    }

    protected final void candidate(P pos, double paid, boolean onSurface) {
        double left = distance.applyAsDouble(pos, goal);
        double nearest = alongGround ? horizontal.applyAsDouble(pos, goal) + 1e-6 * paid : left;
        if (onSurface) surface.consider(pos, nearest, paid, left * walkCost);
        any.consider(pos, nearest, paid, left * walkCost);
    }

    protected final boolean outsideRadius(P pos) {
        if (distance.applyAsDouble(start, pos) < 512) return false;
        clipped++;
        return true;
    }

    public final int visited() { return done.size(); }
    public final boolean done() { return over; }
    public final boolean reached() { return reached; }
    protected final boolean exhausted() { return queue.isEmpty(); }
    protected final int clipped() { return clipped; }

    public final boolean grind() { return run(Integer.MAX_VALUE, false, 0); }
    public final boolean thinkUpTo(int cells) { return run(cells, false, 0); }
    public final boolean think(double millis) {
        return run(Integer.MAX_VALUE, true, System.nanoTime() + (long)(millis * 1_000_000));
    }

    private boolean run(int cells, boolean timed, long until) {
        if (over) return true;
        while (!queue.isEmpty() && visited() < nodes) {
            if (visited() >= cells || timed && System.nanoTime() - until >= 0) return false;
            P pos = queue.remove().pos;
            if (!done.add(pos)) continue;
            double paid = best.get(pos);
            opened(pos, paid);
            if (pos.equals(goal)) {
                reached = true;
                break;
            }
            expand(pos, paid);
        }
        over = true;
        return true;
    }

    public final String candidates() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < GREED.length; i++) {
            P pos = surface.ends.get(i);
            if (pos == null) continue;
            if (text.length() > 0) text.append(" · ");
            text.append(String.format(Locale.ROOT, "%.1f→%s %.0f", GREED[i], describe(pos), surface.scores[i]));
        }
        return text.length() == 0 ? "нет" : text.toString();
    }

    private P endpoint(boolean aiming) {
        if (reached) return goal;
        if (!aiming) return surface.closest.equals(start) ? any.closest : surface.closest;
        for (Candidates<P> group : Arrays.asList(surface, any)) {
            for (P pos : group.ends) {
                if (pos != null && distance.applyAsDouble(pos, start) > 5) return pos;
            }
        }
        return start;
    }

    protected final List<M> path(boolean aiming, Function<M, P> from) {
        List<M> result = new ArrayList<>();
        P at = endpoint(aiming);
        while (!start.equals(at)) {
            M edge = cameFrom.get(at);
            if (edge == null) return Collections.emptyList();
            result.add(edge);
            at = from.apply(edge);
        }
        Collections.reverse(result);
        return result;
    }
}
