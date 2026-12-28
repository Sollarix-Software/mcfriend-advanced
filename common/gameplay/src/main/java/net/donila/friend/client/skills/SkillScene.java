package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.client.skills.SkillTree.Node;
import net.donila.friend.client.skills.SkillTree.Fan;
import net.donila.friend.client.skills.SkillAnimation.Shard;
import net.donila.friend.client.skills.SkillTree.Bond;
import net.donila.friend.client.skills.SkillReveal.Breaks;
import net.donila.friend.client.skills.SkillReveal.Kind;
import net.donila.friend.client.skills.SkillReveal.Spark;
import net.donila.friend.platform.ClientOnly;

/** Animation and drawing order of the combat and mining trees. Only the canvas and assets are native. */
@ClientOnly
abstract class SkillScene<T> {
    private static final double[] DARKER = {0.0, 0.45, 0.65, 0.8, 0.9};
    private final SkillReveal reveal;
    private final SkillTree tree;
    private final List<Node> nodes;
    private final int offset, rim, cx, cy, plaqueHalf;
    private final boolean mining;
    private final T shadow, header, steps, frame, chain, lock, nodeShadow;

    SkillScene(boolean mining, SkillReveal reveal, T shadow, T header, T steps, T frame, T chain, T lock, T nodeShadow) {
        this.mining = mining;
        this.reveal = reveal;
        tree = mining ? MineTree.TREE : FightTree.TREE;
        nodes = mining ? MineTree.NODE : FightTree.NODE;
        offset = mining ? 3 : 0;
        rim = 9 + offset;
        cx = 185 + offset;
        cy = 122 + offset;
        plaqueHalf = mining ? 72 : 36;
        this.shadow = shadow;
        this.header = header;
        this.steps = steps;
        this.frame = frame;
        this.chain = chain;
        this.lock = lock;
        this.nodeShadow = nodeShadow;
    }

    abstract void push();
    abstract void pop();
    abstract void move(double x, double y, double z);
    abstract void scale(float x, float y, float z);
    abstract void tint(double r, double g, double b, double alpha);
    abstract void reset();
    abstract double pixel(double value);
    abstract void image(T tex, double x, double y, double w, double h, int u, int v, int uw, int vh, int tw, int th);
    abstract void icon(T tex, int x, int y, int w, int h);
    abstract void paint(double x, double y, double x1, double y1, int color);
    abstract void fillRect(int x, int y, int x1, int y1, int color);
    abstract void clip(double x, double y, double x1, double y1);
    abstract void unclip();
    abstract void edge(double sx, double sy, double sw, double sh, double x, double y);
    abstract void cap(int i, double x, double y);
    abstract void xp(double alpha);
    abstract void links(double elapsed);

    final void drawLinks(double t) {
        boolean opens = Double.isInfinite(t);
        List<Bond> all = tree.links();
        int[] howMany = new int[all.size()];

        for (int i = 0; i < all.size(); i++) {
            Bond with = all.get(i);
            double share2 = 1.0;
            if (!opens) {
                double t0 = SkillAnimation.beganMug(with.a().st(), with.a().row()) + 150.0;
                double t1 = SkillAnimation.beganMug(with.b().st(), with.b().row()) + 150.0;
                share2 = SkillAnimation.heldDown((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
            }

            howMany[i] = (int)Math.ceil(with.point2().size() * share2);
        }

        for (int ixx = 0; ixx < all.size(); ixx++) {
            for (int j = 0; j < howMany[ixx]; j++) {
                int[] p = all.get(ixx).point2().get(j);
                fillRect(p[0] - 1, p[1] - 1, p[0] + 2, p[1] + 2, -956301312);
            }
        }

        for (int ix = 0; ix < all.size(); ix++) {
            Bond withX = all.get(ix);
            int c = this.reveal.opens(withX.a()) && this.reveal.opens(withX.b()) ? -1 : -8224120;

            for (int j = 0; j < howMany[ix]; j++) {
                int[] p = withX.point2().get(j);
                fillRect(p[0], p[1], p[0] + 1, p[1] + 1, c);
            }
        }
    }

    abstract T ring(Node node, int growth, boolean white);
    abstract void item(String name, boolean volume, int floor, float handX, float handY,
                       double x, double y, double scale, double angle, boolean darker, double shadow, double alpha);
    abstract void shard(Shard o, double x, double y, boolean wall);

    private static final List<List<Shard>> SHARD_WALL = new ArrayList<>();
    private static final List<List<Shard>> SHARD_NODE = new ArrayList<>();

    static {
        for (int i = 0; i < 4; i++) {
            SHARD_WALL.add(SkillAnimation.shard(4, 7 + 13 * i));
            SHARD_NODE.add(SkillAnimation.shard(2, 101 + 17 * i));
        }
    }

    private void resting(Node n) {
        boolean darker = this.reveal.kind(n) != Kind.EXISTS;
        double x = n.cx() + n.sx();
        double y = n.cy() + n.sy();
        item(n.icon(), n.volume(), n.floor(), n.handX(), n.handY(), x, y + 2.0, 1.0, 0.0, false, 0.6, 1.0);
        item(n.icon(), n.volume(), n.floor(), n.handX(), n.handY(), x, y, 1.0, 0.0, darker, 0.0, 1.0);
    }

    private void active(Node n, double f) {
        if (f <= 0.001) {
            this.resting(n);
        } else {
            Kind in = this.reveal.kind(n);
            boolean darker = in != Kind.EXISTS;
            double lightN = in == Kind.MAY ? Math.min(1.0, Math.max(0.0, f)) : 0.0;
            double cx = n.cx() + n.sx();
            double cy = n.cy() + n.sy() - f;
            double toward = 1.0 + 0.12 * f;
            double kt = 1.0 + 0.04 * f;
            double shift = 2.0 + f;
            double al = Math.min(1.0, Math.max(0.0, f * 4.0));
            double shadow = 0.6 - 0.1 * f;
            boolean pair = n.fan().size() == 1;
            double own = pair ? -n.fan().get(0).corner2() / 2.0F : 0.0;

            for (Fan time : n.fan()) {
                double corner2 = (pair ? time.corner2() / 2.0F : time.corner2()) * f;
                item(time.icon(), false, 32, n.handX(), n.handY(), cx, cy + shift, kt, corner2, false, shadow, al);
            }

            item(n.icon(), n.volume(), n.floor(), n.handX(), n.handY(), cx, cy + shift, kt, own * f, false, shadow, 1.0);

            for (Fan time : n.fan()) {
                double corner2 = (pair ? time.corner2() / 2.0F : time.corner2()) * f;
                item(time.icon(), false, 32, n.handX(), n.handY(), cx, cy, toward, corner2, darker, 0.0, al);
                if (lightN > 0.0) {
                    item(time.icon(), false, 32, n.handX(), n.handY(), cx, cy, toward, corner2, false, 0.0, al * lightN);
                }
            }

            item(n.icon(), n.volume(), n.floor(), n.handX(), n.handY(), cx, cy, toward, own * f, darker, 0.0, 1.0);
            if (lightN > 0.0) {
                item(n.icon(), n.volume(), n.floor(), n.handX(), n.handY(), cx, cy, toward, own * f, false, 0.0, lightN);
            }
        }
    }

    private void shards(double sight) {
        if (this.reveal.unlock != null) {
            double T = 0.9;
            clip(rim, rim, 361 + offset, 235 + offset);
            if (this.reveal.unlock.with > 0) {
                heap(SHARD_WALL.get(this.reveal.unlock.with - 1), 10 + offset + this.reveal.unlock.with * 70, 142.0 + offset, (sight - 450.0) / 1000.0, 4, T);
            }

            for (int j = 0; j < this.reveal.unlock.breaks.size(); j++) {
                Breaks l = this.reveal.unlock.breaks.get(j);
                heap(SHARD_NODE.get(j % SHARD_NODE.size()), l.n().cx(), l.n().cy(), (sight - l.t() - 250.0) / 1000.0, 2, T);
            }

            unclip();
        }
    }

    private void heap(List<Shard> pieces, double x0, double y0, double elapsed, int size, double duration) {
        if (elapsed < 0 || elapsed > duration) return;
        double alpha = elapsed < duration * 0.66 ? 1.0 : Math.max(0, 1 - (elapsed - duration * 0.66) / (duration * 0.34));
        tint(1, 1, 1, alpha);
        for (Shard o : pieces) {
            double x = pixel(x0 + o.x0() + o.vx() * elapsed);
            double y = pixel(y0 + o.y0() + o.vy() * elapsed + 450 * elapsed * elapsed);
            shard(o, x, y, size == 4);
        }
        reset();
    }

    abstract void plaque(double x, double y);
    abstract int measure(String text);
    abstract void number(String text, double x, double y, int color, double alpha);
    void rails(double x, double w, double ix, double iy, double iw, double ih) {}
    void brackets(double x, double y, double w, double h) {}
    void lantern(double x, double y, double w, double h) {}

    final void draw(double t, double sight, long now) {
        boolean opens = Double.isInfinite(t);
        double[] floor2 = opens ? new double[]{cx, cy} : SkillAnimation.sizeWindow(t, offset);
        double X = cx - floor2[0];
        double Y = cy - floor2[1];
        double w = 2.0 * floor2[0];
        double h = 2.0 * floor2[1];
        int sw = 2 * cx + 40, sh = 2 * cy + 40;
        push();
        move(cx, cy, 0);
        scale((float)(floor2[0] / cx), (float)(floor2[1] / cy), 1.0F);
        image(shadow, -sw / 2.0, -sh / 2.0, sw, sh, 0, 0, sw * 2, sh * 2, sw * 2, sh * 2);
        pop();
        double inX = X + rim;
        double inY = Y + rim;
        double inW = w - 2 * rim;
        double inH = h - 2 * rim;
        if (inW > 0.0 && inH > 0.0) {
            paint(pixel(inX), pixel(inY), pixel(inX + inW), pixel(inY + inH), -15856624);
            clip(inX, inY, inX + inW, inY + inH);
            image(header, cx - 304.0, pixel(inY), 608.0, 40.0, 0, 0, 608, 40, 608, 40);
            rails(X, w, inX, inY, inW, Math.min(inH, 40.0));

            for (int i = 0; i < 5; i++) {
                double a = SkillAnimation.smooth(SkillAnimation.heldDown((t - 330.0 - i * 70.0) / 180.0, 0.0, 1.0));
                if (!(a <= 0.0)) {
                    int xa = i == 0 ? 0 : 1 + i * 70;
                    int xb = i == 4 ? 352 : 1 + (i + 1) * 70;
                    tint(1.0, 1.0, 1.0, a);
                    image(steps, rim + xa, rim + 40.0, xb - xa, 186.0, xa * 4, 0, (xb - xa) * 4, 744, 1408, 744);
                    reset();
                }
            }

            unclip();
        }

        if (w == cx * 2 && h == cy * 2) {
            int fw = 2 * cx + 4, fh = 2 * cy + 4;
            image(frame, pixel(X - 2.0), pixel(Y - 2.0), fw, fh, 0, 0, fw, fh, fw, fh);
        } else {
            double sourceW = 2 * cx + 256, sourceH = 2 * cy + 256;
            double border = rim + 2.0;
            double outer = mining ? border + 2 : border;
            double dw = Math.min(w + 2.0, sourceW + 2.0);
            double dh = Math.min(h + 2.0, sourceH + 2.0);
            double left = 2.0 + (sourceW - dw) / 2.0, top = 2.0 + (sourceH - dh) / 2.0;
            edge(1.0, top, outer, dh, X - 1.0, cy - dh / 2.0);
            edge(1.0 + sourceW - rim, top, border, dh, X + w - rim - 1.0, cy - dh / 2.0);
            edge(left, 1.0, dw, outer, cx - dw / 2.0, Y - 1.0);
            edge(left, 1.0 + sourceH - rim, dw, border, cx - dw / 2.0, Y + h - rim - 1.0);
        }

        brackets(X, Y, w, h);
        int corner = mining ? 30 : 26;
        cap(0, X - 2.0, Y - 2.0);
        cap(1, X + w + 2.0 - corner, Y - 2.0);
        cap(2, X - 2.0, Y + h + 2.0 - corner);
        cap(3, X + w + 2.0 - corner, Y + h + 2.0 - corner);
        double ao = SkillAnimation.smooth(SkillAnimation.heldDown((t - 330.0) / 200.0, 0.0, 1.0));
        if (ao > 0.0) {
            xp(ao);
        }

        links(t);
        List<Node> visible = new ArrayList<>();
        Map<Node, double[]> measure = new HashMap<>();

        for (Node n : nodes) {
            double q = opens ? 1.0 : (t - SkillAnimation.beganMug(n.st(), n.row())) / 600.0;
            double m = q <= 0.0 ? 0.0 : (q >= 1.0 ? 1.0 : SkillAnimation.springy(q, 1.25, 0.8));
            if (Math.abs(m - 1.0) < 0.005) {
                m = 1.0;
            }

            if (m > 0.001) {
                visible.add(n);
                measure.put(n, new double[]{m, SkillAnimation.heldDown(q * 4.0, 0.0, 1.0)});
            }
        }

        Node isTaken = reveal.take != null && opens ? reveal.take.n : null;

        for (Node n : visible) {
            if (n != isTaken) {
                double[] ma = measure.get(n);
                push();
                move(n.cx(), n.cy() + 2.0F, 0.0F);
                scale((float)ma[0], (float)ma[0], 1.0F);
                tint(1.0, 1.0, 1.0, ma[1]);
                icon(nodeShadow, -26, -26, 52, 52);
                reset();
                pop();
            }
        }

        for (Node n : visible) {
            if (n != isTaken) {
                double m = measure.get(n)[0];
                push();
                move(n.cx(), n.cy(), 0.0F);
                scale((float)m, (float)m, 1.0F);
                icon(ring(n, opens ? SkillAnimation.growth(reveal.move2(n).v) : 0, false), -24, -24, 48, 48);
                pop();
            }
        }

        List<Node> alongOrder = new ArrayList<>(visible);
        alongOrder.sort(Comparator.comparingDouble(nx -> reveal.move2(nx).v));
        int layer2 = 0;

        for (Node n : alongOrder) {
            push();
            move(0.0F, 0.0F, 30 + 30 * layer2++);
            double m = measure.get(n)[0];
            if (n == isTaken) {
                takeFrame(n, now);
            } else if (m < 1.0) {
                push();
                move(n.cx(), n.cy(), 0.0F);
                scale((float)m, (float)m, 1.0F);
                move(-n.cx(), -n.cy(), 0.0F);
                resting(n);
                lock(n, sight);
                pop();
            } else {
                active(n, opens ? reveal.move2(n).v : 0.0);
                lock(n, sight);
            }

            pop();
        }

        push();
        move(0.0F, 0.0F, 600.0F);
        veil(t, sight, X, Y, w, h);
        lantern(X, Y, w, h);
        double pt = opens ? 1.0 : (t - 250.0) / 420.0;
        if (pt > 0.0) {
            double m = pt >= 1.0 ? 1.0 : SkillAnimation.springy(pt, 1.25, 0.8);
            if (Math.abs(m - 1.0) < 0.005) {
                m = 1.0;
            }

            double trX = cx - plaqueHalf;
            double trY = Y - 7.0;
            if (m == 1.0) {
                plaque(pixel(trX), pixel(trY));
            } else if (m > 0.001) {
                push();
                move(trX + plaqueHalf, trY + 13.0, 0.0);
                scale((float)m, (float)m, 1.0F);
                plaque(-plaqueHalf, -13.0);
                pop();
            }
        }

        if (sight >= 0.0) {
            shards(sight);
        }

        pop();
    }

    private double dimmer(int st, double sight) {
        int k = 0;
        boolean withUnlock = false;

        for (int with = 1; with < st; with++) {
            if (reveal.closes(with)) {
                k++;
                if (reveal.unlock != null && reveal.unlock.with == with) {
                    withUnlock = true;
                }
            }
        }

        if (k == 0) {
            return 0.0;
        } else if (withUnlock && sight >= 0.0) {
            double p = SkillAnimation.smooth(SkillAnimation.heldDown((sight - 750.0) / 400.0, 0.0, 1.0));
            return DARKER[k] + (DARKER[k - 1] - DARKER[k]) * p;
        } else {
            return DARKER[k];
        }
    }

    private void lock(Node n, double sight) {
        if (reveal.kind(n) == Kind.NO) {
            double dx = 0.0;
            double dy = 0.0;
            if (reveal.unlock != null && sight >= 0.0) {
                for (Breaks l : reveal.unlock.breaks) {
                    if (l.n() == n) {
                        if (sight >= l.t() + 250.0) {
                            return;
                        }

                        if (sight >= l.t()) {
                            double τ = sight - l.t();
                            dx = 0.8 * Math.sin(τ / 40.0 * 2.0 * Math.PI);
                            dy = 0.3 * Math.sin(τ / 33.0 * 2.0 * Math.PI);
                        }
                    }
                }
            }

                push();
            move(n.cx() - 5.0F + dx, n.cy() - 7.0F + dy, 0.0);
            tint(0.0, 0.0, 0.0, 0.7);
            icon(lock, 1, 1, 10, 14);
            reset();
            icon(lock, 0, 0, 10, 14);
            pop();
        }
    }

    private void veil(double t, double sight, double X, double Y, double w, double h) {
        boolean opens = Double.isInfinite(t);
        double x0 = rim;
        double y0 = rim;
        double x1 = (rim + 352.0);
        double y1 = (rim + 226.0);
        if (!opens) {
            x0 = Math.max(x0, X + rim);
            x1 = Math.max(x0, Math.min(x1, X + w - rim));
            y0 = Math.max(y0, Y + rim);
            y1 = Math.max(y0, Math.min(y1, Y + h - rim));
        }

        clip(x0, y0, x1, y1);

        for (int i = 1; i < 5; i++) {
            double ts = dimmer(i + 1, sight);
            if (!(ts <= 0.0)) {
                double a = opens ? 1.0 : SkillAnimation.smooth(SkillAnimation.heldDown((t - 330.0 - i * 70.0) / 180.0, 0.0, 1.0));
                if (!(a <= 0.0)) {
                    int xa = 1 + i * 70;
                    int xb = i == 4 ? 352 : 1 + (i + 1) * 70;
                    fillRect(rim + xa, rim + 40, rim + xb, rim + 226, SkillAnimation.withAlpha(-16251382, ts));
                }
            }
        }

        wall2(t, sight);
        unclip();
        lockWall(t, sight);
    }

    private void wall2(double t, double sight) {
        boolean opens = Double.isInfinite(t);
        int lifts = rim + 56;
        int vc = (int)Math.ceil(19.5) * 12;

        for (int with = 1; with <= 4; with++) {
            double a = opens ? 1.0 : SkillAnimation.smooth(SkillAnimation.heldDown((t - 330.0 - with * 70.0) / 180.0, 0.0, 1.0));
            if (!(a <= 0.0)) {
                double end = reveal.closes(with) ? (rim + 226.0) : lifts;
                if (reveal.unlock != null && sight >= 0.0 && reveal.unlock.with == with) {
                    end = (rim + 226.0) - (rim + 226 - lifts) * SkillAnimation.chainMove((sight - 530.0) / 900.0);
                }

                double kind = end - (rim + 40.0);
                if (!(kind <= 0.0)) {
                    int SEAM = rim + 1 + with * 70;
                    double ys = (rim + 40.0) - (vc - kind) % 12.0;

                    for (int shadow = 1; shadow >= 0; shadow--) {
                        clip(SEAM - 3 + shadow, rim + 40 + shadow, SEAM + 3 + shadow, rim + 40 + shadow + kind);
                        if (shadow == 1) {
                            tint(0.0, 0.0, 0.0, 0.5 * a);
                        } else {
                            tint(1.0, 1.0, 1.0, a);
                        }

                        for (double y = ys; y < (rim + 40.0) + kind; y += 12.0) {
                            image(chain, SEAM - 3 + shadow, y + shadow, 6.0, 12.0, 0, 0, 6, 12, 6, 12);
                        }

                        reset();
                        unclip();
                    }
                }
            }
        }
    }

    private void lockWall(double t, double sight) {
        boolean opens = Double.isInfinite(t);
        double ser = (rim + 133.0);

        for (int with = 1; with <= 4; with++) {
            boolean unlock = reveal.unlock != null && sight >= 0.0 && reveal.unlock.with == with;
            if ((reveal.closes(with) || unlock) && (!unlock || !(sight >= 450.0))) {
                double q = opens ? 1.0 : (t - SkillAnimation.beganMug(with + 1, 0)) / 600.0;
                double m = q <= 0.0 ? 0.0 : (q >= 1.0 ? 1.0 : SkillAnimation.springy(q, 1.25, 0.8));
                if (Math.abs(m - 1.0) < 0.005) {
                    m = 1.0;
                }

                if (!(m <= 0.001)) {
                    double dx = 0.0;
                    double dy = 0.0;
                    if (unlock) {
                        double STRENGTH = 1.5 * Math.min(1.0, 0.35 + sight / 450.0);
                        dx = STRENGTH * Math.sin(sight / 45.0 * 2.0 * Math.PI);
                        dy = 0.35 * STRENGTH * Math.sin(sight / 37.0 * 2.0 * Math.PI);
                    }

                    String numbers2 = String.valueOf(unlock ? 0 : tree.remained(with));
                    push();
                    move(rim + 1 + with * 70 + dx, ser + dy, 0.0);
                    scale((float)m, (float)m, 1.0F);
                    move(-10.0F, -14.0F, 0.0F);
                    push();
                    scale(2.0F, 2.0F, 1.0F);
                    tint(0.0, 0.0, 0.0, 0.48999999999999994);
                    icon(lock, 1, 1, 10, 14);
                    reset();
                    icon(lock, 0, 0, 10, 14);
                    pop();
                    number(numbers2, Math.round(10.0 - (measure(numbers2) - 1) / 2.0), 17.0, -1, 1.0);
                    pop();
                }
            }
        }
    }

    private void takeFrame(Node n, long now) {
        double tr = now - reveal.take.t0;
        double s = tr < 70.0 ? 1.0 + 0.16 * (1.0 - Math.pow(1.0 - tr / 70.0, 2.0)) : 1.0 + SkillAnimation.swingIdle((tr - 70.0) / 1000.0, 0.16, 9.0, 24.1660973353061);
        if (Math.abs(s - 1.0) < 0.004) {
            s = 1.0;
        }

        double white = tr < 260.0 ? 0.9 * Math.pow(1.0 - tr / 260.0, 2.0) : 0.0;
        double f = reveal.move2(n).v;
        int r2 = SkillAnimation.growth(f);
        float cx = n.cx();
        float cy = n.cy();
        push();
        move(cx, cy, 0.0F);
        scale((float)s, (float)s, 1.0F);
        move(-cx, -cy, 0.0F);
        icon(nodeShadow, (int)cx - 26, (int)cy - 24, 52, 52);
        icon(ring(n, r2, false), (int)cx - 24, (int)cy - 24, 48, 48);
        if (white > 0.0) {
            tint(1.0, 1.0, 1.0, white);
            icon(ring(n, r2, true), (int)cx - 24, (int)cy - 24, 48, 48);
            reset();
        }

        active(n, f);
        pop();
        clip(rim, rim, rim + 352, rim + 226);

        for (Spark i2 : reveal.take.spark) {
            if (!(tr > i2.alive2())) {
                double τ = tr / 1000.0;
                double q = tr / i2.alive2();
                double x = pixel(cx + i2.x0() + i2.vx() * τ);
                double y = pixel(cy + i2.y0() + i2.vy() * τ + 450.0 * τ * τ);
                double a = q < 0.7 ? 1.0 : Math.max(0.0, 1.0 - (q - 0.7) / 0.3);
                paint(x, y, x + i2.r2(), y + i2.r2(), SkillAnimation.withAlpha(i2.cv(), a));
            }
        }

        unclip();
    }
}
