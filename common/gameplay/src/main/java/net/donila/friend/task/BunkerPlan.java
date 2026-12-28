package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;

/** Place the walls facing danger first and leave a removable way out. */
abstract class BunkerPlan<W,P,F,M> {
    abstract P feet(BoryaEntity who);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P freeze(P p);
    abstract P down(P p);
    abstract boolean empty(W w, P p);
    abstract boolean grounded(BoryaEntity who);
    abstract double size(BoryaEntity who);
    abstract boolean place(BoryaEntity who, W w, P p);
    abstract void center(BoryaEntity who, P p);
    abstract boolean dry(W w,P p);
    abstract double ground(W w,P p);
    abstract Iterable<F> horizontal();
    abstract int dx(F f);
    abstract int dz(F f);
    abstract double mx(M mob);
    abstract double mz(M mob);
    abstract M enemy(BoryaEntity who);
    abstract double distance(M mob, P p);
    abstract P adjacent(P p,F f);
    abstract P point(int x,int y,int z);
    abstract boolean full(W w,P p);
    abstract boolean replaceable(W w,P p);
    abstract M blocker(W w,P p);
    abstract void repel(BoryaEntity who, M mob);
    abstract boolean blocked(BoryaEntity who,W w,P p);
    abstract double ticks(W w, P p, BoryaEntity who);

    static final int PLACES = 4;
    static final int PLACES_CLOSE = 2;
    static final double CLOSE = 3.0;
    static final int WAIT_CELL = 20;
    static final int PUSH_OFF_TIME_N = 2;
    static final int PUSH_OFF_EVERY = 12;
    static final double ON_PREP_PLACE = 0.8;
    P lower;
    private final List<P> must = new ArrayList<>();
    final List<P> setDown = new ArrayList<>();
    private final List<F> sides = new ArrayList<>();
    private int top;
    private long placesIn;
    private int wait;
    private int notOnPrepGround;
    int pushed;
    private long pushedIn;

    boolean prepare(BoryaEntity who, W w, M enemy) {
        if (ErrandWorld.wet(who) || who.isInLava()) return false;
        P base = feet(who);
        for (int i = 0; i < 3 && empty(w, down(base)); i++) base = down(base);
        if (empty(w, down(base)) || !base.equals(feet(who)) && !dry(w, base)) return false;
        lower = freeze(base);
        return calculation(who, w, enemy) && !must.isEmpty() && Burrow.block(who) >= must.size();
    }

    private boolean calculation(BoryaEntity who, W world3, M offFrom) {
        this.must.clear();
        this.sides.clear();
        double feet = grounded(who) && this.lower.equals(feet(who)) ? who.getY() : ground(world3, this.lower);
        this.top = (int)Math.floor(feet + size(who) - 0.001);
        for (F side : horizontal()) this.sides.add(side);
        if (offFrom != null) {
            double dx = mx(offFrom) - (x(this.lower) + 0.5);
            double dz = mz(offFrom) - (z(this.lower) + 0.5);
            this.sides.sort(Comparator.comparingDouble(toward -> -(dx(toward) * dx + dz(toward) * dz)));
        }

        for (F sides : this.sides) {
            P nearby = adjacent(this.lower, sides);

            for (int y = y(this.lower); y <= this.top; y++) {
                if (!this.accountFor(world3, point(x(nearby), y, z(nearby)))) {
                    return false;
                }
            }
        }

        return this.accountFor(world3, point(x(this.lower), this.top + 1, z(this.lower)));
    }

    private boolean accountFor(W world3, P where) {
        if (full(world3, where)) {
            return true;
        }

        if (!replaceable(world3, where)) {
            return false;
        }

        this.must.add(where);
        return true;
    }

    boolean wait2() {
        return this.wait > 0;
    }

    boolean ready() {
        return this.must.isEmpty();
    }

    boolean onPrepPlace(BoryaEntity who) {
        double dx = who.getX() - (x(this.lower) + 0.5);
        double dz = who.getZ() - (z(this.lower) + 0.5);
        double dy = who.getY() - y(this.lower);
        return dx * dx + dz * dz <= 0.6400000000000001 && dy >= -1.5 && dy <= 3.5;
    }

    void hold(BoryaEntity who) { center(who, lower); }

    boolean building3(BoryaEntity who, W world3) {
        long now2 = MinePort.now(who);
        this.hold(who);
        if (now2 < this.placesIn) {
            return true;
        }

        this.must.removeIf(whereX -> full(world3, whereX));
        if (this.must.isEmpty()) {
            return true;
        }

        M angry = enemy(who);
        P whereTo = null;
        double nearest = Double.MAX_VALUE;

        for (P where : this.must) {
            if (!blocked(who, world3, where)) {
                boolean roof = x(where) == x(this.lower) && z(where) == z(this.lower);
                double far = angry != null && !roof ? distance(angry, where) : 8.988465674311579E307;
                if (whereTo == null || far < nearest) {
                    whereTo = where;
                    nearest = far;
                }
            }
        }

        if (whereTo == null) {
            this.pushOff(who, world3, now2);
            return ++this.wait < 20;
        }

        if (!grounded(who) && x(whereTo) == x(this.lower) && z(whereTo) == z(this.lower) && this.notOnPrepGround++ < 20) {
            return true;
        }

        this.wait = 0;
        if (!place(who, world3, whereTo)) {
            return false;
        }

        this.must.remove(whereTo);
        this.setDown.add(whereTo);
        this.placesIn = now2 + (who.enemy().nearby(who, 3.0) ? 2 : 4);
        return true;
    }

    private void pushOff(BoryaEntity who, W world3, long now2) {
        if (this.pushed < 2 && now2 >= this.pushedIn) {
            for (P where : this.must) {
                M angry = blocker(world3, where);
                if (angry != null) {
                    this.pushed++;
                    this.pushedIn = now2 + 12L;
                    repel(who, angry);
                    return;
                }
            }
        }
    }

    List<P> whatBreaks(BoryaEntity who, W world3) {
        List<P> exit = new ArrayList<>();

        for (int i = this.sides.size() - 1; i >= 0 && exit.isEmpty(); i--) {
            P nearby = adjacent(this.lower, this.sides.get(i));
            List<P> sides = new ArrayList<>();

            for (int y = this.top; y >= y(this.lower); y--) {
                sides.add(point(x(nearby), y, z(nearby)));
            }

            if (this.setDown.containsAll(sides)) {
                exit.addAll(sides);
            }
        }

        List<P> what = new ArrayList<>(exit);

        for (P where : this.setDown) {
                if (!what.contains(where) && ticks(world3, where, who) <= 60.0) {
                what.add(where);
            }
        }

        return what.isEmpty() ? new ArrayList<>(this.setDown) : what;
    }
}
