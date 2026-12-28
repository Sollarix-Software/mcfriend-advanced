package net.donila.friend.client.skills;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.donila.friend.client.skills.SkillTree.Node;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.skills.FightProgress;
import net.donila.friend.talk.Language;
import net.donila.friend.skills.MineProgress;

/** Lifecycle shared by the mining and combat skill trees. Native screens draw the current frame. */
@ClientOnly
abstract class SkillReveal {
    private final SkillTree tree;
    private final List<Node> nodes;
    private final boolean mining;
    private final Set<Integer> showWall = new HashSet<>();
    private final Set<String> showNode = new HashSet<>();
    private final Map<String, Move> move2 = new HashMap<>();
    private boolean pickaxeFlared;
    long openShort = Long.MIN_VALUE;
    long hintTextWith = -1L;
    Node under;
    Unlock unlock;
    Taking take;

    SkillReveal(boolean mining) {
        this.mining = mining;
        tree = mining ? MineTree.TREE : FightTree.TREE;
        nodes = mining ? MineTree.NODE : FightTree.NODE;
    }

    abstract boolean request(String id);
    abstract void syncTree();
    abstract void reject();
    abstract void soundCall();
    abstract void soundOpens(double elapsed);
    abstract void soundTake(double elapsed);
    abstract void soundUnlock(double elapsed);
    abstract Node hovered();
    void showPickaxe() {}

    List<FightScreen.TextRow> rows(Node n, java.util.function.ToIntFunction<String> width) {
        List<FightScreen.TextRow> line = new ArrayList<>();
        line.add(new FightScreen.TextRow(n.name(), 16777215));

        for (String s : BranchHints.wrap(n.joke(), 190, width)) {
            line.add(new FightScreen.TextRow(s, 11184810));
        }

        for (String s : BranchHints.wrap(n.give(), 190, width)) {
            line.add(new FightScreen.TextRow(s, 5636095));
        }

        if (mining && "сам".equals(n.id())) {
            line.add(new FightScreen.TextRow("Пока очень забаговано", 16733525));
        }

        Kind in = this.kind(n);
        if (in != Kind.EXISTS && (this.take == null || this.take.n != n)) {
            if (mining && MineTree.pickaxe(n)) {
                line.add(new FightScreen.TextRow("Откроется сама, в шахте с тобой", 9079434));
            } else if (mining && MineProgress.soon(n.id())) {
                line.add(new FightScreen.TextRow("Скоро", 9079434));
            } else if (in == Kind.MAY) {
                FightScreen.TextRow s = new FightScreen.TextRow("Можно взять — нужно очко", 16755200);
                s.tail = Language.tr(FightScreen.EASTER_EGG);
                s.tail2 = Language.tr(FightScreen.EASTER_EGG_2);
                line.add(s);
            } else {
                if (this.behindWall(n.st())) {
                    line.add(new FightScreen.TextRow("Откроется позже", 9079434));
                }

                Node p = tree.previous(n);
                if (p != null && !taken(p.id())) {
                    line.add(new FightScreen.TextRow(Language.tr("Требуется навык: «") + p.name() + Language.tr("»"), 9079434));
                }
            }
        } else {
            line.add(new FightScreen.TextRow("Взято", 5635925));
        }

        return line;
    }

    private boolean taken(String id) {
        return mining ? MineProgress.take(id) : FightProgress.take(id);
    }

    private void rememberShow() {
        if (mining) MineProgress.show2(new ArrayList<>(showWall), new ArrayList<>(showNode));
        else FightProgress.show2(new ArrayList<>(showWall), new ArrayList<>(showNode));
        syncTree();
    }

    void open() {
        List<Integer> with = mining ? MineProgress.showWall() : FightProgress.showWall();
        List<String> by = mining ? MineProgress.showNode() : FightProgress.showNode();
        if (with != null && by != null) {
            this.showWall.addAll(with);
            this.showNode.addAll(by);
        } else {
            for (int i = 1; i <= 4; i++) {
                if (tree.wallOpens(i)) {
                    this.showWall.add(i);
                }
            }

            for (Node n : nodes) {
                if (tree.reachable(n)) {
                    this.showNode.add(n.id());
                }
            }

            this.rememberShow();
        }

        this.pickaxeFlared = mining && MineProgress.take("к1") && !MineProgress.pickaxeShow();
    }

    boolean closes(int after) {
        return !this.showWall.contains(after);
    }

    boolean behindWall(int st) {
        for (int with = 1; with < st; with++) {
            if (this.closes(with)) {
                return true;
            }
        }

        return false;
    }

    Kind kind(Node n) {
        if (this.take != null && this.take.n == n && !this.take.flared) {
            return Kind.MAY;
        } else if (this.pickaxeFlared && MineTree.pickaxe(n)) {
            return Kind.MAY;
        } else if (taken(n.id())) {
            return Kind.EXISTS;
        } else {
            return this.showNode.contains(n.id()) ? Kind.MAY : Kind.NO;
        }
    }

    boolean opens(Node n) {
        return this.kind(n) != Kind.NO;
    }

    private static List<Spark> spark(Node n) {
        double h = 7.0;

        for (char c : n.id().toCharArray()) {
            h = (h * 31.0 + c) % 2.147483647E9;
        }

        SkillAnimation.Case with = new SkillAnimation.Case(h);
        int[] CV = new int[]{-1, -7859, -3168};
        List<Spark> out = new ArrayList<>();

        for (int i = 0; i < 12; i++) {
            double by = (-200.0 + 220.0 * (i + with.next()) / 12.0) * Math.PI / 180.0;
            double sk = 55.0 + 50.0 * with.next();
            out.add(
                new Spark(
                    13.0 * Math.cos(by),
                    13.0 * Math.sin(by),
                    Math.cos(by) * sk,
                    Math.sin(by) * sk - 50.0 - 60.0 * with.next(),
                    520.0 + 240.0 * with.next(),
                    with.next() < 0.7 ? 2 : 1,
                    CV[i % 3]
                )
            );
        }

        return out;
    }

    void countedAll() {
        for (int i = 1; i <= 4; i++) {
            if (tree.wallOpens(i)) {
                this.showWall.add(i);
            }
        }

        for (Node n : nodes) {
            if (tree.reachable(n) || taken(n.id())) {
                this.showNode.add(n.id());
            }
        }

        this.unlock = null;
        this.rememberShow();
        if (mining && MineProgress.take("к1")) {
            showPickaxe();
            this.pickaxeFlared = false;
        }
    }

    Move move2(Node n) {
        return this.move2.computeIfAbsent(n.id(), id -> new Move());
    }

    void pointAt(Node above, long now) {
        for (Node n : nodes) {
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
                x.v = x.goals2 == 1 ? x.offFrom + (1.0 - x.offFrom) * SkillAnimation.withFlight(t) : x.offFrom * (1.0 - SkillAnimation.smooth(t));
                x.go2 = t < 1.0;
            }
        }
    }

    Node found(double mouseX, double mouseY) {
        if (this.openShort == -1L && this.unlock == null) {
            if (this.under != null && Math.hypot(mouseX + 0.5 - this.under.cx(), mouseY + 0.5 - this.under.cy()) <= 19.0) {
                return this.under;
            }

            for (Node n : nodes) {
                if (Math.hypot(mouseX + 0.5 - n.cx(), mouseY + 0.5 - n.cy()) <= 16.0) {
                    return n;
                }
            }

            return null;
        } else {
            return null;
        }
    }

    void take2(Node n, long now) {
        if (openShort != -1L || unlock != null || take != null || kind(n) != Kind.MAY) return;
        if ((mining && MineTree.pickaxe(n)) || !request(n.id())) {
            reject();
            return;
        }
        take = new Taking(n, now);
    }

    private void next(long now) {
        if (this.openShort == -1L && this.unlock == null) {
            int with = 0;

            for (int i = 1; i <= 4; i++) {
                if (this.closes(i) && tree.wallOpens(i)) {
                    with = i;
                    break;
                }
            }

            List<Node> who2 = new ArrayList<>();

            for (Node n : nodes) {
                if (!this.showNode.contains(n.id()) && tree.reachable(n) && (with > 0 ? n.st() == with + 1 : !this.behindWall(n.st()))) {
                    who2.add(n);
                }
            }

            if (with > 0) {
                who2.sort(Comparator.comparingInt(Node::row));
            } else {
                if (who2.isEmpty()) {
                    return;
                }

                who2.sort(Comparator.comparingInt(Node::st).thenComparingInt(Node::row));
            }

            List<Breaks> breaks = new ArrayList<>();

            for (int j = 0; j < who2.size(); j++) {
                breaks.add(new Breaks(who2.get(j), (with > 0 ? 1150.0 : 150.0) + j * 300.0));
            }

            this.under = null;
            this.pointAt(null, now);
            this.unlock = new Unlock(with, breaks);
        }
    }

    private double endUnlock() {
        double t = this.unlock.with > 0 ? 1430.0 : 0.0;

        for (Breaks l : this.unlock.breaks) {
            t = Math.max(t, l.t() + 250.0 + 900.0);
        }

        return t;
    }

    private void unlocked(long now) {
        Unlock o = this.unlock;
        this.unlock = null;
        if (o.with > 0 && tree.wallOpens(o.with)) {
            this.showWall.add(o.with);
        }

        for (Breaks l : o.breaks) {
            if (tree.reachable(l.n()) || taken(l.n().id())) {
                this.showNode.add(l.n().id());
            }
        }

        this.rememberShow();
        this.next(now);
    }

    void clock(long now) {
        if (this.openShort == Long.MIN_VALUE) {
            this.openShort = now;
        }

        if (this.openShort != -1L) {
            double t = now - this.openShort;
            this.soundOpens(t);
            if (t >= SkillAnimation.endOpens(nodes)) {
                this.openShort = -1L;
                if (this.pickaxeFlared) {
                    this.pickaxeFlared = false;
                    showPickaxe();
                    this.take = new Taking(tree.node("к1"), now);
                } else {
                    this.next(now);
                }
            }
        } else if (this.take != null) {
            double tr = now - this.take.t0;
            this.soundTake(tr);
            this.take.flared = true;
            if (tr >= 760.0) {
                this.take = null;
                this.next(now);
            }
        } else if (this.unlock != null) {
            if (this.unlock.t0 < 0L) {
                this.unlock.t0 = now;
            }

            double sight = now - this.unlock.t0;
            this.soundUnlock(sight);
            if (sight >= this.endUnlock()) {
                this.unlocked(now);
            }
        }

        Node n2 = hovered();
        if (n2 != this.under) {
            this.under = n2;
            this.pointAt(n2, now);
            if (n2 != null) {
                this.soundCall();
                this.hintTextWith = now;
            }
        }

        this.step2(now);
    }

    @ClientOnly
    static final class Taking {
        final Node n;
        final long t0;
        boolean flared;
        final Set<String> was = new HashSet<>();
        final List<Spark> spark;

        Taking(Node n, long t0) {
            this.n = n;
            this.t0 = t0;
            this.spark = spark(n);
        }
    }

    @ClientOnly
    enum Kind {
        EXISTS,
        MAY,
        NO;
    }

    @ClientOnly
    record Spark(double x0, double y0, double vx, double vy, double alive2, int r2, int cv) {
    }

    @ClientOnly
    record Breaks(Node n, double t) {
    }

    @ClientOnly
    static final class Unlock {
        final int with;
        final List<Breaks> breaks;
        long t0 = -1L;
        final Set<String> was = new HashSet<>();

        Unlock(int with, List<Breaks> breaks) {
            this.with = with;
            this.breaks = breaks;
        }
    }

    @ClientOnly
    static final class Move {
        int goals2;
        double offFrom;
        double v;
        long t0;
        boolean go2;
    }
}
