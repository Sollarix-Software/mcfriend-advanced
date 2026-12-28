package net.donila.friend.task;


import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.move.Carved;

/** Remove our own temporary structures without cutting off the path back home. */
abstract class StructureRemoval<W,P,D> implements Task {
    abstract W world(BoryaEntity who);
    abstract boolean loaded(W level, P cell);
    abstract boolean stands(W level, P cell);
    abstract boolean occupied(W level, P cell);
    abstract boolean grounded(BoryaEntity who);
    abstract void forget(BoryaEntity who, P cell);
    abstract List<P> remembered(BoryaEntity who);
    abstract boolean remove(BoryaEntity who, W level, P cell);
    abstract void send(BoryaEntity who, P target);
    abstract void clearCracks(BoryaEntity who, P target);
    abstract P frozen(P pos);
    abstract int x(P pos);
    abstract int y(P pos);
    abstract int z(P pos);
    abstract P cell(double x, double y, double z);
    abstract P offset(P pos, int x, int y, int z);
    abstract P relative(P pos, D side);
    abstract Iterable<D> horizontal();
    abstract D[] directions();
    abstract boolean collision(W level, P pos);
    abstract boolean clear(Carved map, P pos);
    abstract Carved without(W level, P pos);
    abstract boolean safe(W level, Carved map, P pos, double growth);
    abstract boolean reachable(W level, BoryaEntity who, P from, P block, Set<P> route);
    abstract double distance(BoryaEntity who, P from);

    static final int RANK = 1;
    static final double HOME_NEAREST = 32.0;
    static final double OWN_YARD = 48.0;
    static final int PILLAR = 3;
    static final double NEARBY_WITH_TOP = 8.0;
    static final double HAND = 4.5;
    static final int FALLS = 3;
    static final int GO_LONG = 400;
    static final int PLACE = 3;
    static final int YOU_ON_PREP_HIM_LOC = 1200;
    static final int LOOK_EVERY = 20;
    private P goals2;
    private P became;
    private int place;
    private final Set<P> notBecame = new HashSet<>();
    private int trip = -1;
    private long goTo;
    private boolean ended;
    private final Map<P, Long> later = new HashMap<>();
    private final Set<P> climbedDown = new HashSet<>();
    private long lookIn = -1L;
    private boolean was;
    static final int WILL_REACH_CELL = 4000;
    static final double HOME_NEARBY = 3.5;
    static final int WILL_REACH_BEHIND_TICK = 500;
    private final Set<P> pending = Collections.emptySet();
    private P willReachFor;
    private Set<P> willReachFromWhere;
    private ArrayDeque<P> willReachQueue;
    private boolean willReachReady;
    private double willReachMs;
    private double willReachLongTick;
    private int willReachTick;

    @Override
    public String name() {
        return "разобрать стройку";
    }

    @Override
    public int rank() {
        return 1;
    }

    @Override
    public String doing() {
        return this.goals2 == null ? "разбирает своё" : "разбирает свой блок " + this.goals2;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!who.ordered() && !who.isSleeping() && !ErrandWorld.wet(who) && !who.building2().block2().isEmpty() && ErrandWorld.server(who)) {
            long now = MinePort.now(who);
            if (this.lookIn < 0L || now - this.lookIn >= 20L) {
                this.lookIn = now;
                this.was = !this.what(who, world(who)).isEmpty();
            }

            return this.was;
        } else {
            return false;
        }
    }

    @Override
    public void begin(BoryaEntity who) {
        this.ended = false;
        this.newName();
    }

    @Override
    public void tick(BoryaEntity who) {
        if (ErrandWorld.server(who)) {
            W world3 = world(who);
            long now = MinePort.now(who);
            if (this.goals2 != null && !stands(world3, this.goals2)) {
                forget(who, this.goals2);
                this.newName();
            }

            if (this.goals2 == null) {
                if (!grounded(who)) {
                    return;
                }

                List<P> inWork = this.what(who, world3);
                if (inWork.isEmpty()) {
                    this.ended = true;
                    return;
                }

                this.goals2 = next(world3, inWork, new HashSet<>(remembered(who)));
            }

            P b = this.goals2;

            if (occupied(world3, b)) {
                deferred3(who, b, now);
                return;
            }

            Set<P> willReach = this.willReach(world3, who, b);
            if (willReach != pending) {
                if (grounded(who) && reachable(world3, who, null, b, willReach)) {
                    if (this.trip >= 0 && who.trip() == this.trip) {
                        who.stop();
                    }

                    this.trip = -1;
                    if (remove(who, world3, b)) {
                        forget(who, b);
                        McFriend.LOGGER.info("Боря: разобрал свой блок {}, помню ещё {}", b, who.building2().block2().size());
                        this.newName();
                    }
                } else if (this.trip < 0 || who.trip() != this.trip || now >= this.goTo) {
                    if (this.became != null) {
                        if (this.trip >= 0 && who.trip() == this.trip) {
                            who.stop();
                        }

                        this.notBecame.add(this.became);
                        this.place++;
                    }

                    this.trip = -1;
                    this.became = this.place < 3 ? this.place3(world3, who, b, willReach) : null;
                    if (this.became == null) {
                        this.leftBehind(who, b);
                    } else {
                        who.building3(false);
                        who.swimming(false);
                        send(who, became);
                        this.trip = who.trip();
                        this.goTo = now + 400L;
                    }
                }
            }
        } else {
            this.ended = true;
        }
    }

    @Override
    public void end(BoryaEntity who) {
        if (this.trip >= 0 && who.trip() == this.trip) {
            who.stop();
        }

        if (this.goals2 != null) {
            clearCracks(who, goals2);
        }

        this.newName();
        this.climbedDown.clear();
        this.trip = -1;
        this.lookIn = -1L;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.ended;
    }

    private void newName() {
        this.goals2 = null;
        this.became = null;
        this.place = 0;
        this.notBecame.clear();
        this.willReachFor = null;
        this.willReachFromWhere = null;
        this.willReachQueue = null;
        this.willReachReady = false;
    }

    private Set<P> willReach(W world3, BoryaEntity who, P b) {
        HomeMemory.Home home = who.home().home();
        if (home == null || this.climbedDown.contains(b) || Math.hypot(x(b) + 0.5 - home.x(), z(b) + 0.5 - home.z()) > 32.0) {
            return null;
        }

        if (b.equals(this.willReachFor) && this.willReachReady) {
            return this.willReachFromWhere;
        }

        long began = System.nanoTime();
        Carved kind = without(world3, b);
        double growth = ErrandWorld.height(who);
        boolean withBegan = !b.equals(this.willReachFor) || this.willReachQueue == null;
        if (withBegan) {
            this.willReachFor = frozen(b);
            this.willReachFromWhere = new HashSet<>();
            this.willReachQueue = new ArrayDeque<>();
            this.willReachReady = false;
            this.willReachMs = 0.0;
            this.willReachLongTick = 0.0;
            this.willReachTick = 0;
        }

        ArrayDeque<P> queue = this.willReachQueue;
        Set<P> were = this.willReachFromWhere;

        for (int dx = -4; withBegan && dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    P toward = cell(home.x() + dx, home.lower() + dy, home.z() + dz);
                    if (Math.hypot(x(toward) + 0.5 - home.x(), z(toward) + 0.5 - home.z()) <= 3.5
                        && safe(world3, kind, toward, growth)
                        && were.add(toward)) {
                        queue.add(toward);
                    }
                }
            }
        }

        int take = 0;

        while (!queue.isEmpty() && were.size() < 4000 && take++ < 500) {
            P hereTo = queue.poll();

            for (D sides : horizontal()) {
                for (int dy : new int[]{0, -1, 1, 2, 3}) {
                    P fromThere = offset(relative(hereTo, sides), 0, dy, 0);
                    if (!were.contains(fromThere) && safe(world3, kind, fromThere, growth)) {
                        boolean empty = true;

                        for (int y = 2; y <= dy + 1 && empty; y++) {
                            P above = offset(hereTo, 0, y, 0);
                            empty = clear(kind, above);
                        }

                        if (empty) {
                            were.add(fromThere);
                            queue.add(fromThere);
                        }
                    }
                }
            }
        }

        double ms = (System.nanoTime() - began) / 1000000.0;
        this.willReachMs += ms;
        this.willReachLongTick = Math.max(this.willReachLongTick, ms);
        this.willReachTick++;
        if (!queue.isEmpty() && were.size() < 4000) {
            return pending;
        }

        this.willReachReady = true;
        this.willReachQueue = null;
        McFriend.LOGGER
            .info(
                "Боря: разобрать — откуда дойду до дома без блока {}: клеток {}, сосчитано за {} мс в {} тиков (самый долгий тик {} мс)",
                new Object[]{
                    b,
                    were.size(),
                    String.format(Locale.ROOT, "%.1f", this.willReachMs),
                    this.willReachTick,
                    String.format(Locale.ROOT, "%.1f", this.willReachLongTick)
                }
            );
        return were;
    }

    private List<P> what(BoryaEntity who, W world3) {
        long now2 = MinePort.now(who);
        List<P> exists = new ArrayList<>();

        for (P b : remembered(who)) {
            if (loaded(world3, b)) {
                if (!stands(world3, b)) {
                    forget(who, b);
                } else {
                    Long to = this.later.get(b);
                    if (to == null || now2 >= to) {
                        exists.add(b);
                    }
                }
            }
        }

        List<P> inWork = new ArrayList<>();
        HomeMemory.Home home = who.home().home();
        if (home != null && Math.hypot(who.getX() - home.x(), who.getZ() - home.z()) <= 48.0) {
            for (P b : exists) {
                if (Math.hypot(x(b) + 0.5 - home.x(), z(b) + 0.5 - home.z()) <= 32.0) {
                    inWork.add(b);
                }
            }
        }

        this.climbedDown.addAll(up(who, exists));

        for (P b : exists) {
            if (this.climbedDown.contains(b) && !inWork.contains(b)) {
                inWork.add(b);
            }
        }

        return inWork;
    }

    private List<P> up(BoryaEntity who, List<P> exists) {
        if (!grounded(who)) {
            return Collections.emptyList();
        }

        Set<P> own = new HashSet<>(exists);
        int feet = (int)Math.floor(who.getY() + 0.01);

        for (P b : exists) {
            if (y(b) <= feet - 1
                && y(b) >= feet - 2
                && !own.contains(offset(b, 0, 1, 0))
                && !(Math.abs(x(b) + 0.5 - who.getX()) > 8.0)
                && !(Math.abs(z(b) + 0.5 - who.getZ()) > 8.0)) {
                List<P> pillar2 = new ArrayList<>();

                for (P toward = b; own.contains(toward); toward = offset(toward, 0, -1, 0)) {
                    pillar2.add(toward);
                }

                if (pillar2.size() >= 3) {
                    return pillar2;
                }
            }
        }

        return Collections.emptyList();
    }

    private P next(W world3, List<P> inWork, Set<P> own) {
        Map<P, Integer> far = offFromSupport(world3, inWork, own);
        return inWork.stream().max(Comparator.comparingInt(this::y).thenComparingInt(b -> far.getOrDefault(b, Integer.MAX_VALUE))).orElse(null);
    }

    private Map<P, Integer> offFromSupport(W world3, List<P> inWork, Set<P> own) {
        Map<P, Integer> far = new HashMap<>();
        ArrayDeque<P> queue = new ArrayDeque<>();
        Set<P> in = new HashSet<>(inWork);

        for (P b : inWork) {
            for (D sides : directions()) {
                P r2 = relative(b, sides);
                if (!own.contains(r2) && collision(world3, r2)) {
                    far.put(b, 0);
                    queue.add(b);
                    break;
                }
            }
        }

        while (!queue.isEmpty()) {
            P b = queue.poll();

            for (D sides : directions()) {
                P r2 = relative(b, sides);
                if (in.contains(r2) && !far.containsKey(r2)) {
                    far.put(r2, far.get(b) + 1);
                    queue.add(r2);
                }
            }
        }

        return far;
    }

    private P place3(W world3, BoryaEntity who, P b, Set<P> willReach) {
        double growth = ErrandWorld.height(who);
        P best = null;
        double nearest = Double.MAX_VALUE;

        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                for (int dy = -4; dy <= (willReach != null ? 3 : 1); dy++) {
                    P m = offset(b, dx, dy, dz);
                    if (!this.notBecame.contains(m) && safe(world3, null, m, growth)) {
                        if (reachable(world3, who, m, b, willReach)) {
                            double d3 = distance(who, m);
                            if (d3 < nearest) {
                                nearest = d3;
                                best = m;
                            }
                        }
                    }
                }
            }
        }

        return best;
    }

    private void leftBehind(BoryaEntity who, P b) {
        Set<P> own = new HashSet<>(remembered(who));
        int howMany = 0;

        for (P toward = b; own.contains(toward); toward = offset(toward, 0, -1, 0)) {
            forget(who, toward);
            howMany++;
        }

        McFriend.LOGGER.info("Боря: свой блок {} не достать — оставляю его и под ним, {} бл", b, howMany);
        this.newName();
    }

    private void deferred3(BoryaEntity who, P b, long now2) {
        Set<P> own = new HashSet<>(remembered(who));

        for (P toward = b; own.contains(toward); toward = offset(toward, 0, -1, 0)) {
            this.later.put(toward, now2 + 1200L);
        }

        McFriend.LOGGER.info("Боря: ты стоишь на моём блоке {} — минуту не трогаю", b);
        this.newName();
    }
}
