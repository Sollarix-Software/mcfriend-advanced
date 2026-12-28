package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;

/** Fixed-length chains, including the hand constraint while the player drags a lamp. */
@ClientOnly
final class LanternMotion {
    private static final String HANDLE = "lantern_handle";
    private static final String BODY = "lantern_body";
    private static final String LINK = "chain_link";
    private static final String RIB = "chain_edge";
    private static final String HOOK_L = "hook_left";
    private static final String HOOK_P = "hook_right";
    private static final ChainLink[] LINK_TOP;
    private static final ChainLink[] LINK_SIDE;
    static {
        LINK_TOP = new ChainLink[]{new ChainLink(8.0, 1.0, HANDLE, 32, 10, -16, -2), new ChainLink(10.0, 4.0, BODY, 32, 22, -16, 0)};
        LINK_SIDE = new ChainLink[]{
            new ChainLink(8.0, 1.0, LINK, 6, 8, -3, 0),
            new ChainLink(4.0, 1.0, RIB, 6, 4, -3, 0),
            new ChainLink(8.0, 1.0, HANDLE, 32, 10, -16, -2),
            new ChainLink(10.0, 2.0, BODY, 32, 22, -16, 0)
        };
    }

    private double mouseX;
    private double mouseY;
    private long opened;
    final Lantern[] lantern = new Lantern[]{
        new Lantern(), new Lantern(), new Lantern(), new Lantern()
    };
    private long lanternT = -1L;
    int grip = -1;

    static Place[] placeLantern(double X, double Y, double w, double h) {
        Place[] all = new Place[4];
        int floor2 = 3;
        if (w >= 104.0 && h >= 64.0) {
            double pY = Y + 12.0 + 1.0 + 6.0;
            all[0] = new Place(X + 36.0, pY, 0, LINK_TOP, 1, null, 0.0, 0.0);
            all[1] = new Place(X + w - 36.0, pY, 0, LINK_TOP, 1, null, 0.0, 0.0);
        }

        double sy = Y + 12.0 + 40.0 + Math.floor((h - 24.0 - 40.0) / 2.0) - floor2;
        if (sy > Y + 30.0 && sy + 50.0 < Y + h - 30.0) {
            int chain = 12;
            all[2] = new Place(X + 12.0 + 7.0, sy + 7.0, chain, LINK_SIDE, 2, HOOK_L, X + 12.0 - 1.0, sy);
            all[3] = new Place(X + w - 12.0 - 8.0, sy + 7.0, chain, LINK_SIDE, 2, HOOK_P, X + w - 12.0 - 10.0, sy);
        }

        return all;
    }

    private static double length(Place m) {
        double s = 0.0;

        for (ChainLink z2 : m.link()) {
            s += z2.L();
        }

        return s;
    }

    private static double[][] pointLantern(Place m, double[] corner) {
        int n = m.link().length;
        double[] xs = new double[n];
        double[] ys = new double[n];
        double x = m.px();
        double y = m.py();

        for (int k = 0; k < n; k++) {
            double a = corner != null ? corner[k] : 0.0;
            x += m.link()[k].L() * Math.sin(a);
            y += m.link()[k].L() * Math.cos(a);
            xs[k] = x;
            ys[k] = y;
        }

        return new double[][]{xs, ys};
    }

    static double[] cornerLantern(Place m, Lantern f) {
        int n = m.link().length;
        double[] out = new double[n];
        double x = m.px();
        double y = m.py();

        for (int k = 0; k < n; k++) {
            out[k] = Math.atan2(f.x[k] - x, f.y[k] - y);
            x = f.x[k];
            y = f.y[k];
        }

        return out;
    }

    static double[] glassLantern(Place m, Lantern f) {
        double[][] tr = f != null && f.x != null && f.x.length == m.link().length ? pointLantern(m, cornerLantern(m, f)) : pointLantern(m, null);
        int n = tr[0].length;
        return new double[]{tr[0][n - 1], tr[1][n - 1]};
    }

    private double[] goalsHand(Place m, Lantern f) {
        double R = 0.0;

        for (int k = 0; k <= m.gripBehind(); k++) {
            R += m.link()[k].L();
        }

        double cmX = f.offset ? f.cmX : 0.0;
        double cmY = f.offset ? f.cmY : 0.0;
        double x = this.mouseX + 0.5 + cmX - m.px();
        double y = this.mouseY + 0.5 + cmY - m.py();
        double a = Math.max(-Math.PI * 5.0 / 9.0, Math.min(Math.PI * 5.0 / 9.0, Math.atan2(x, y)));
        double r = Math.max(3.0, Math.min(R - 0.05, Math.hypot(x, y)));
        return new double[]{m.px() + r * Math.sin(a), m.py() + r * Math.cos(a)};
    }

    private double[] windowNow(long now) {
        if (opened != -1L && opened != Long.MIN_VALUE) {
            double[] floor2 = SkillAnimation.sizeWindow(now - opened, 3);
            return new double[]{188.0 - floor2[0], 125.0 - floor2[1], 2.0 * floor2[0], 2.0 * floor2[1]};
        } else {
            return new double[]{0.0, 0.0, 376.0, 250.0};
        }
    }

    void step(long now, long opened, double mouseX, double mouseY) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        this.opened = opened;
        double dt = this.lanternT < 0L ? 0.0 : Math.min((now - this.lanternT) / 1000.0, 0.03333333333333333);
        this.lanternT = now;
        double[] o = this.windowNow(now);
        Place[] place2 = placeLantern(o[0], o[1], o[2], o[3]);

        for (int i = 0; i < 4; i++) {
            Place m = place2[i];
            Lantern f = this.lantern[i];
            if (m == null) {
                f.x = null;
            } else {
                ChainLink[] zv = m.link();
                int n = zv.length;
                int with = n - 1;
                double R = length(m);
                boolean caught = this.grip == i;
                if (f.x == null || f.x.length != n) {
                    double[][] tr = pointLantern(m, null);
                    f.x = tr[0];
                    f.y = tr[1];
                    f.hp = tr[0].clone();
                    f.upShort = tr[1].clone();
                    f.x0 = m.px();
                    f.y0 = m.py();
                    f.calm = true;
                    f.hold = false;
                    f.span = 0.0;
                    if (opened != -1L && m.hook() != null) {
                        for (int k = 0; k < n; k++) {
                            double d3 = (f.y[k] - m.py()) / R;
                            f.hp[k] = f.hp[k] + (i == 2 ? 1 : -1) * 0.8 * d3 * d3;
                        }

                        f.calm = false;
                    }
                }

                if (!f.calm || caught || m.px() != f.x0 || m.py() != f.y0) {
                    double nose = 0.88;
                    double dx = (m.px() - f.x0) * nose;
                    double dy = (m.py() - f.y0) * nose;
                    f.x0 = m.px();
                    f.y0 = m.py();

                    for (int k = 0; k < n; k++) {
                        f.x[k] = f.x[k] + dx;
                        f.y[k] = f.y[k] + dy;
                        f.hp[k] = f.hp[k] + dx;
                        f.upShort[k] = f.upShort[k] + dy;
                    }

                    if (dt > 0.0) {
                        if (f.hold && !caught) {
                            double stock = Math.max(0.0, f.y[with] - (m.py() + R * Math.cos(Math.PI * 2.0 / 3.0)));
                            double may = dt * Math.sqrt(2000.0 * stock);
                            double v = Math.hypot(f.x[with] - f.hp[with], f.y[with] - f.upShort[with]);
                            if (v > may) {
                                double toward = may / v;

                                for (int k = 0; k < n; k++) {
                                    f.hp[k] = f.x[k] - (f.x[k] - f.hp[k]) * toward;
                                    f.upShort[k] = f.y[k] - (f.y[k] - f.upShort[k]) * toward;
                                }
                            }
                        }

                        double tail = !caught && opened == -1L ? Math.max(0.0, 1.0 - f.span / 1.5) : 0.0;
                        double zat = Math.exp(-(1.4 + 7.0 * tail) * dt);
                        double gg = 1000.0 * dt * dt;

                        for (int k = 0; k < n; k++) {
                            double vx = (f.x[k] - f.hp[k]) * zat;
                            double vy = (f.y[k] - f.upShort[k]) * zat;
                            f.hp[k] = f.x[k];
                            f.upShort[k] = f.y[k];
                            f.x[k] = f.x[k] + vx;
                            f.y[k] = f.y[k] + (vy + gg);
                        }

                        int h = m.gripBehind();
                        if (caught && !f.hold) {
                            double[][] along = pointLantern(m, cornerLantern(m, f));
                            f.offset = h != n - 1;
                            if (f.offset) {
                                f.cmX = along[0][h] - this.mouseX - 0.5;
                                f.cmY = along[1][h] - this.mouseY - 0.5;
                            }
                        }

                        if (caught) {
                            double[] r2 = this.goalsHand(m, f);
                            f.x[h] = r2[0];
                            f.y[h] = r2[1];
                        }

                        double[] obr = new double[n];

                        for (int k = 0; k < n; k++) {
                            obr[k] = caught && k == h ? 0.0 : 1.0 / zv[k].m();
                        }

                        for (int passageWay = 0; passageWay < 12; passageWay++) {
                            for (int j = 0; j < n; j++) {
                                int k = passageWay % 2 == 1 ? n - 1 - j : j;
                                double ax = k > 0 ? f.x[k - 1] : m.px();
                                double ay = k > 0 ? f.y[k - 1] : m.py();
                                double wa = k > 0 ? obr[k - 1] : 0.0;
                                double wb = obr[k];
                                if (wa + wb != 0.0) {
                                    double ex = f.x[k] - ax;
                                    double ey = f.y[k] - ay;
                                    double d = Math.hypot(ex, ey);
                                    if (d == 0.0) {
                                        d = 1.0E-6;
                                    }

                                    double misc = (d - zv[k].L()) / d / (wa + wb);
                                    if (k > 0) {
                                        f.x[k - 1] = f.x[k - 1] + ex * misc * wa;
                                        f.y[k - 1] = f.y[k - 1] + ey * misc * wa;
                                    }

                                    f.x[k] = f.x[k] - ex * misc * wb;
                                    f.y[k] = f.y[k] - ey * misc * wb;
                                }
                            }
                        }
                    }

                    double[][] tr = pointLantern(m, null);
                    double[][] along = pointLantern(m, cornerLantern(m, f));
                    double disable = 0.0;
                    double speed = 0.0;

                    for (int k = 0; k < n; k++) {
                        disable = Math.max(disable, Math.hypot(along[0][k] - tr[0][k], along[1][k] - tr[1][k]));
                        speed = Math.max(speed, Math.hypot(f.x[k] - f.hp[k], f.y[k] - f.upShort[k]));
                    }

                    f.hold = caught;
                    if (!caught && disable < 0.1 && speed < 0.02) {
                        f.x = tr[0];
                        f.y = tr[1];
                        f.hp = tr[0].clone();
                        f.upShort = tr[1].clone();
                        f.calm = true;
                        f.span = 0.0;
                    } else {
                        f.calm = false;
                        if (dt > 0.0) {
                            double v = Math.hypot(f.x[with] - f.hp[with], f.y[with] - f.upShort[with]) / dt;
                            double H = Math.max(0.0, tr[1][with] - f.y[with]) + v * v / 2000.0;
                            f.span = Math.sqrt(2.0 * R * H);
                        }
                    }
                }
            }
        }
    }

    int hit(long opened, boolean unlocking, double mouseX, double mouseY) {
        if (opened == -1L && !unlocking) {
            Place[] place2 = placeLantern(0.0, 0.0, 376.0, 250.0);

            for (int i = 0; i < 4; i++) {
                Place m = place2[i];
                if (m != null) {
                    double[] with = glassLantern(m, this.lantern[i]);
                    if (Math.hypot(mouseX + 0.5 - with[0], mouseY + 0.5 - with[1]) <= 11.0) {
                        return i;
                    }
                }
            }

            return -1;
        } else {
            return -1;
        }
    }

    @ClientOnly
    static final class Lantern {
        double[] x;
        double[] y;
        double[] hp;
        double[] upShort;
        double x0;
        double y0;
        double span;
        double cmX;
        double cmY;
        boolean calm = true;
        boolean hold;
        boolean offset;
    }

    @ClientOnly
    record Place(double px, double py, int chain, ChainLink[] link, int gripBehind, String hook, double kx, double ky) {
    }

    @ClientOnly
    record ChainLink(double L, double m, String tex, int w, int h, int ox, int oy) {
    }
}
