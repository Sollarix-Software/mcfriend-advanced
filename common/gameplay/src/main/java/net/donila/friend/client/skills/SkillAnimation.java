package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.donila.friend.client.skills.SkillTree.Node;
import net.donila.friend.platform.ClientOnly;

/** The fight and mining trees share a timeline, including the lock and node animations. */
@ClientOnly
final class SkillAnimation {
    private SkillAnimation() {}

    private static final String[] LOCK_CELL = new String[]{".###.", "#####", "##.##", "#####", "#####", "#####", "#####"};

    @ClientOnly
    record Shard(int u, int v, double x0, double y0, double vx, double vy) {
    }

    @ClientOnly
    static final class Case {
        double sl;

        Case(double GRAIN) {
            this.sl = GRAIN;
        }

        double next() {
            this.sl = (this.sl * 1.103515245E9 + 12345.0) % 2.1474836E9F;
            return this.sl / 2.1474836E9F;
        }
    }

    static double heldDown(double x, double a, double b) {
        return Math.max(a, Math.min(b, x));
    }

    static double withFlight(double t, double c1) {
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    static double withFlight(double t) {
        return withFlight(t, 1.70158);
    }

    static double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    static double springy(double t, double a, double p) {
        if (t <= 0.0) {
            return 0.0;
        }

        if (t >= 1.0) {
            return 1.0;
        }

        a = Math.max(1.0, a);
        double s = p / (Math.PI * 2) * Math.asin(1.0 / a);
        return a * Math.pow(2.0, -10.0 * t) * Math.sin((t - s) * 2.0 * Math.PI / p) + 1.0;
    }

    static double swingIdle(double τ, double a, double k, double ω) {
        return a * Math.exp(-k * τ) * (Math.cos(ω * τ) + k / ω * Math.sin(ω * τ));
    }

    static double windowProgress(double t, double t0, double t1) {
        double p = heldDown((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
        return p >= 1.0 ? 1.0 : withFlight(p, 1.4);
    }

    static double[] sizeWindow(double t, int inset) {
        double ex = windowProgress(t, 0.0, 192.0);
        double ey = windowProgress(t, 128.0, 320.0);
        return new double[]{14.0 + (171.0 + inset) * ex, 14.0 + (108.0 + inset) * ey};
    }

    static double beganMug(int st, int row) {
        return 420.0 + (st - 1) * 80.0 + row * 30.0;
    }

    static double endOpens(List<Node> nodes) {
        double t = Math.max(Math.max(300.0, 320.0), Math.max(670.0, 790.0));
        t = Math.max(t, 530.0);

        for (Node n : nodes) {
            t = Math.max(t, beganMug(n.st(), n.row()) + 600.0);
        }

        return t;
    }

    static double chainMove(double p) {
        if (p <= 0.0) {
            return 0.0;
        } else if (p >= 1.0) {
            return 1.0;
        } else {
            double a = heldDown(0.45, 0.05, 0.95);
            if (p < a) {
                double q = p / a;
                return q * q;
            } else {
                double τ = (p - a) / (1.0 - a);
                double ω = (Math.PI * 2) / Math.max(0.05, 0.45);
                double v0 = 2.0 * (1.0 - a) / a;
                return 1.0 + 1.0 * v0 / ω * Math.exp(-5.0 * τ) * Math.sin(ω * τ);
            }
        }
    }

    static List<Shard> shard(int piece, long GRAIN) {
        Case with = new Case(GRAIN);
        List<Shard> out = new ArrayList<>();
        double SH = 5 * piece;
        double IN = 7 * piece;

        for (int j = 0; j < LOCK_CELL.length; j++) {
            for (int i = 0; i < 5; i++) {
                if (LOCK_CELL[j].charAt(i) == '#') {
                    double xx = i * piece;
                    double y = j * piece;
                    double dx = xx + piece / 2.0 - SH / 2.0;
                    double dy = y + piece / 2.0 - IN / 2.0;
                    double len = Math.hypot(dx, dy);
                    if (len == 0.0) {
                        len = 1.0;
                    }

                    double sk = (piece == 4 ? 45 : 35) + 50.0 * with.next();
                    out.add(
                        new Shard(
                            i * piece, j * piece, xx - SH / 2.0, y - IN / 2.0, dx / len * sk + (with.next() - 0.5) * 30.0, dy / len * sk * 0.5 - 90.0 - 60.0 * with.next()
                        )
                    );
                }
            }
        }

        return out;
    }

    static int growth(double v) {
        return v > 0.66 ? 2 : (v > 0.2 ? 1 : 0);
    }

    static void timeN(Set<String> was, String key, double whenName, double t, Runnable what) {
        if (t >= whenName && was.add(key)) {
            what.run();
        }
    }

    static double scatter(double k) {
        return 1.0 + SkillSounds.scatter() * k;
    }

    static int withAlpha(int argb, double a) {
        int aa = (int)Math.round((argb >>> 24 & 0xFF) * heldDown(a, 0.0, 1.0));
        return aa << 24 | argb & 16777215;
    }
}
