package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Language;

/** Client-side layout and progress display. The server validates each purchase independently. */
@ClientOnly
final class SkillTree {
    private final List<Node> nodes;
    private final Set<Integer> independentRows;
    private final int[] required;
    private final Predicate<String> taken;
    private final Predicate<String> available;
    private List<Bond> bonds;

    SkillTree(List<Node> nodes, Set<Integer> independentRows, int[] required,
              Predicate<String> taken, Predicate<String> available) {
        this.nodes = nodes;
        this.independentRows = independentRows;
        this.required = required;
        this.taken = taken;
        this.available = available;
    }

    @ClientOnly
    record Node(
        int inset,
        String id,
        int row,
        int st,
        String icon,
        boolean volume,
        int sx,
        int sy,
        float handX,
        float handY,
        List<Fan> fan,
        int floor,
        String need,
        String name,
        String joke,
        String give
    ) {
        public String name() {
            return Language.tr(this.name);
        }

        public String joke() {
            return Language.tr(this.joke);
        }

        public String give() {
            return Language.tr(this.give);
        }

        float cx() {
            return inset + 10 + this.st * 70 - 35.0F;
        }

        float cy() {
            return inset + 72.0F + this.row * 46;
        }
    }

    @ClientOnly
    record Bond(Node a, Node b, List<int[]> point2) {
    }

    @ClientOnly
    record Fan(String icon, float corner2) {
    }

    Node node(String id) {
        for (Node n : nodes) {
            if (n.id().equals(id)) {
                return n;
            }
        }

        return null;
    }

    Node previous(Node n) {
        if (n.need() != null) {
            return node(n.need());
        }

        if (independentRows.contains(n.row())) {
            return null;
        }

        for (Node m : nodes) {
            if (m.row() == n.row() && m.st() == n.st() - 1) {
                return m;
            }
        }

        return null;
    }

    boolean onlyWall(Node n) {
        Node p = previous(n);
        return p == null || taken.test(p.id());
    }

    int takeTo(int st) {
        int k = 0;

        for (Node n : nodes) {
            if (n.st() <= st && taken.test(n.id())) {
                k++;
            }
        }

        return k;
    }

    int remained(int after) {
        return Math.max(0, required[after - 1] - takeTo(after));
    }

    boolean wallOpens(int after) {
        return remained(after) == 0;
    }

    boolean reachable(Node n) {
        return available.test(n.id());
    }

    private static List<int[]> pointPath(int[][] p) {
        List<int[]> out = new ArrayList<>();

        for (int k = 1; k < p.length; k++) {
            int x0 = p[k - 1][0];
            int y0 = p[k - 1][1];
            int x1 = p[k][0];
            int y1 = p[k][1];
            int dx = Integer.signum(x1 - x0);
            int dy = Integer.signum(y1 - y0);
            int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));

            for (int i = k == 1 ? 0 : 1; i <= n; i++) {
                out.add(new int[]{x0 + dx * i, y0 + dy * i});
            }
        }

        return out;
    }

    List<Bond> links() {
        if (bonds != null) {
            return bonds;
        }

        List<Bond> all = new ArrayList<>();

        for (int r = 0; r < 4; r++) {
            if (!independentRows.contains(r)) {
                List<Node> row = new ArrayList<>();

                for (Node n : nodes) {
                    if (n.row() == r) {
                        row.add(n);
                    }
                }

                row.sort(Comparator.comparingInt(Node::st));

                for (int k = 1; k < row.size(); k++) {
                    Node a = row.get(k - 1);
                    Node b = row.get(k);
                    all.add(new Bond(a, b, pointPath(new int[][]{{(int)a.cx(), (int)a.cy()}, {(int)b.cx(), (int)b.cy()}})));
                }
            }
        }

        for (Node n : nodes) {
            if (n.need() != null) {
                Node a = node(n.need());
                int ax = (int)a.cx();
                int ay = (int)a.cy();
                int bx = (int)n.cx();
                int by = (int)n.cy();
                int d = 4;
                int x = ax - 26;
                int vn = by == ay ? 1 : Integer.signum(by - ay);
                all.add(new Bond(a, n, pointPath(new int[][]{{ax, ay}, {x + d, ay}, {x, ay + vn * d}, {x, by - vn * d}, {x + d, by}, {bx, by}})));
            }
        }

        bonds = all;
        return all;
    }
}
