package net.donila.friend.task;

import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

/** Shortest walk to water or rain, without cutting blocked corners. */
abstract class WaterSearch<P, W> {
    abstract boolean wet(W world, P pos);
    abstract boolean raining(W world, P pos);
    abstract P offset(P pos, int dx, int dz);
    abstract boolean clear(W world, P pos);
    abstract P stand(W world, P pos, double height);

    private static final class Step<P> {
        final P pos;
        final double cost;

        Step(P pos, double cost) {
            this.pos = pos;
            this.cost = cost;
        }
    }

    final P find(W world, P start, double height, boolean rain) {
        PriorityQueue<Step<P>> queue = new PriorityQueue<>((a, b) -> Double.compare(a.cost, b.cost));
        Map<P, Double> best = new HashMap<>();
        queue.add(new Step<>(start, 0));
        best.put(start, 0.0);
        while (!queue.isEmpty()) {
            Step<P> step = queue.poll();
            P pos = step.pos;
            if (step.cost > best.get(pos)) continue;
            if (step.cost > 0 && (wet(world, pos) || rain && raining(world, pos))) return pos;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    boolean diagonal = dx != 0 && dz != 0;
                    if (diagonal && (!clear(world, offset(pos, dx, 0)) || !clear(world, offset(pos, 0, dz)))) continue;
                    double cost = step.cost + (diagonal ? Math.sqrt(2) : 1);
                    if (cost > GoesOut.STEP) continue;
                    P next = stand(world, offset(pos, dx, dz), height);
                    if (next != null && cost < best.getOrDefault(next, Double.MAX_VALUE)) {
                        best.put(next, cost);
                        queue.add(new Step<>(next, cost));
                    }
                }
            }
        }
        return null;
    }
}
