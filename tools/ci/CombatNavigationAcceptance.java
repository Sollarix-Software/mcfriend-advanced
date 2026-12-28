import java.util.Arrays;
import java.util.List;
import net.donila.friend.move.PathSearch;
import net.donila.friend.task.CombatTargets;

public final class CombatNavigationAcceptance {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private static final class Combat extends CombatTargets<Long, Integer> {
        Integer nearby, hit, marked;
        boolean seen, busy, alive = true;
        protected long gameTime(Long now) { return now; }
        protected boolean valid(Long now, Integer mob) { return alive; }
        protected double distance(Long now, Integer mob) { return mob; }
        protected boolean engaged(Integer mob) { return busy; }
        protected boolean visible(Long now, Integer mob) { return seen; }
        protected Integer threat(Long now) { return nearby; }
        protected Integer homeAttacker(Long now) { return hit; }
        protected Integer ownerTarget(Long now) { return 12; }
        protected Integer ping(Long now) { return marked; }

        void test() {
            check(fightTarget(0L) == 12);
            marked = 8;
            hit = 17;
            check(fightTarget(0L) == 8);
            hit = 16;
            nearby = 4;
            check(fightTarget(0L) == 16);
            nearby = 3;
            check(fightTarget(0L) == 3);
            goals2 = 40;
            shiftNGoalsIn = 1;
            check(fightTarget(20L) == 40);
            check(fightTarget(21L) == 3);
            nearby = 17;
            seen = true;
            busy = true;
            check(fightTarget(100L) == 40);
            busy = false;
            check(fightTarget(101L) == 40);
            check(fightTarget(131L) == 40);
            check(fightTarget(132L) == 16);
            beat = true;
            check(fightTarget(133L) == 40);
            alive = false;
            check(fightTarget(134L) == 16);
            alive = true;
            goals2 = 41;
            check(fightTarget(135L) == 16);
        }
    }

    private static final class Graph extends PathSearch<Integer, Integer> {
        Graph(int goal, int limit) {
            super(0, goal, 1, (a, b) -> Math.abs(a - b), (a, b) -> Math.abs(a - b));
            nodes = limit;
        }

        protected String describe(Integer pos) { return pos.toString(); }

        void edge(int from, int to, double cost) {
            if (!closed(to) && improves(to, cost)) enqueue(to, from, cost);
        }

        protected void expand(Integer pos, double paid) {
            candidate(pos, paid, pos != 9);
            if (outsideRadius(pos)) return;
            if (pos == 0) {
                edge(0, 7, 29);
                edge(0, 2, 2);
            } else if (pos == 2) {
                edge(2, 7, paid + 5);
            } else if (pos == 7) {
                edge(7, 9, paid + 2);
            } else if (pos == 9) {
                edge(9, 512, paid + 503);
            }
        }

        List<Integer> route(boolean aiming) { return path(aiming, p -> p); }
        int clippedCount() { return clipped(); }
    }

    public static void main(String[] args) {
        new Combat().test();
        Graph graph = new Graph(9, 20);
        check(!graph.think(0) && graph.visited() == 0);
        check(!graph.thinkUpTo(2) && graph.visited() == 2);
        check(graph.route(true).isEmpty());
        check(graph.grind() && graph.reached() && graph.visited() == 4);
        check(graph.route(false).equals(Arrays.asList(0, 2, 7)));
        check(graph.thinkUpTo(2) && graph.visited() == 4);
        Graph partial = new Graph(10, 4);
        check(partial.grind() && !partial.reached() && partial.visited() == 4);
        check(partial.route(false).equals(Arrays.asList(0, 2)));
        check(partial.route(true).equals(partial.route(false)));
        check(partial.candidates().contains("→7 "));
        Graph clipped = new Graph(700, 50);
        check(clipped.grind() && clipped.visited() == 5 && clipped.clippedCount() == 1);
        Graph same = new Graph(0, 10);
        check(same.done() && same.visited() == 0 && same.route(false).isEmpty());
        System.out.println("COMBAT_NAVIGATION_OK");
    }
}
