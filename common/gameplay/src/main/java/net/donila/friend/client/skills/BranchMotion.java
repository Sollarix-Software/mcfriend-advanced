package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

@ClientOnly
final class BranchMotion {
    private final Branches.Branch branch;
    private final Predicate<Branches.Node> shown;
    private final Map<String, Move> move2 = new HashMap<>();
    Branches.Node under;
    long hintTextWith;

    BranchMotion(Branches.Branch branch, Predicate<Branches.Node> shown) {
        this.branch = branch;
        this.shown = shown;
    }

    boolean hover(Branches.Node above, long now) {
        boolean changed = above != under;
        if (changed) {
            under = above;
            pointAt(above, now);
            if (above != null) hintTextWith = now;
        }
        step2(now);
        return changed && above != null;
    }

    double zoom(Branches.Node n) {
        return move2(n).v;
    }

    List<Branches.Node> alongOrder() {
        List<Branches.Node> nodes = new ArrayList<>();
        for (Branches.Node node : branch.node()) {
            if (shown.test(node)) nodes.add(node);
        }
        nodes.sort((a, b) -> Double.compare(zoom(a), zoom(b)));
        return nodes;
    }

    static int ch(Branches.Node n) {
        return 10 + n.st() * 70 - 35;
    }

    static int tsu(Branches.Node n) {
        return 72 + n.row() * 46;
    }

    private Move move2(Branches.Node n) {
        return this.move2.computeIfAbsent(n.id(), id -> new Move());
    }

    static double withFlight(double t) {
        double c1 = 1.70158;
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    static double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    static int growth(double v) {
        return v > 0.66 ? 2 : (v > 0.2 ? 1 : 0);
    }

    private void pointAt(Branches.Node above, long now) {
        for (Branches.Node n : this.branch.node()) {
            Move x = this.move2(n);
            int goals2 = n == above ? 1 : 0;
            if (x.goals2 != goals2) {
                x.goals2 = goals2;
                x.offFrom = x.v;
                x.t0 = now;
                x.go2 = true;
            }
        }
    }

    private void step2(long now) {
        for (Move x : this.move2.values()) {
            if (x.go2) {
                double t = Math.min(1.0, (double)(now - x.t0) / (x.goals2 == 1 ? 160 : 120));
                x.v = x.goals2 == 1 ? x.offFrom + (1.0 - x.offFrom) * withFlight(t) : x.offFrom * (1.0 - smooth(t));
                x.go2 = t < 1.0;
            }
        }
    }

    Branches.Node found(double x, double y) {
        if (this.under != null && shown.test(this.under) && Math.hypot(x + 0.5 - ch(this.under), y + 0.5 - tsu(this.under)) <= 19.0) {
            return this.under;
        }

        for (Branches.Node n : this.branch.node()) {
            if (shown.test(n) && Math.hypot(x + 0.5 - ch(n), y + 0.5 - tsu(n)) <= 16.0) {
                return n;
            }
        }

        return null;
    }

    @ClientOnly
    private static final class Move {
        int goals2;
        double offFrom;
        double v;
        long t0 = -1L;
        boolean go2;
    }
}
