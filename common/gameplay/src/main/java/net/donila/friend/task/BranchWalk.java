package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** A branch must lead away from the mapped mine and avoid recent or dangerous cells. */
abstract class BranchWalk<P> {
    static final double CRUMBS = 4.0;
    static final int GO_AROUND = 10;
    static final int CELL2 = 700;
    static final double LEASH = 48.0;
    static final int NOT_LONG = 3600;
    static final int PASSAGE_WAY = 8;
    private static final int[][] SIDES = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    final P window;
    final List<P> path = new ArrayList<>();
    final int began;
    boolean back;

    BranchWalk(P window, int tick) {
        this.window = window;
        this.began = tick;
    }

    abstract double distance(P a, P b);

    double length() {
        double length = 0.0;
        P pastTense = this.window;

        for (P point : this.path) {
            length += Math.sqrt(distance(point, pastTense));
            pastTense = point;
        }

        return length;
    }

    interface Grid<P> {
        boolean unexplored(P p);
        P offset(P p, int x, int y, int z);
        boolean walkable(P from, P to, int dy);
    }

    static <P> P explore(P startN, Set<P> steppedTo2, boolean began, Grid<P> grid) {
        steppedTo2.clear();
        Map<P, Integer> step = new HashMap<>();
        ArrayDeque<P> queue = new ArrayDeque<>();
        step.put(startN, 0);
        queue.add(startN);
        steppedTo2.add(startN);
        P best = null;
        boolean passageWay = !began;

        while (!queue.isEmpty() && step.size() < CELL2) {
            P here = queue.poll();
            int step2 = step.get(here);
            if ((best == null && step2 >= 3 || !passageWay && step2 >= PASSAGE_WAY)
                && grid.unexplored(here)) {
                if (best == null) {
                    best = here;
                }

                passageWay |= step2 >= PASSAGE_WAY;
            }

            if (step2 < GO_AROUND) {
                for (int[] with : SIDES) {
                    for (int dy = -1; dy <= 1; dy++) {
                        P thereTo = grid.offset(here, with[0], dy, with[1]);
                        if (!step.containsKey(thereTo) && grid.walkable(here, thereTo, dy)) {
                            step.put(thereTo, step2 + 1);
                            queue.add(thereTo);
                            steppedTo2.add(thereTo);
                        }
                    }
                }
            }
        }

        return !passageWay && step.size() < CELL2 ? null : best;
    }

}
