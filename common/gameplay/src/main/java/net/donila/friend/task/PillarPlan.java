package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;

/** Preserve exact placed states and dimension while jumping and dismantling. */
abstract class PillarPlan<W,P,M,S> {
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
    abstract P up(P p, int dy);
    abstract P beside(P p, int dx, int dz);
    abstract S state(W w,P p);
    abstract boolean air(S s);
    abstract boolean soft(S s);
    abstract Object block(S s);
    abstract String label(P p);
    abstract Object dimension(W w);
    abstract boolean present(BoryaEntity who,W w);
    abstract double enemyHeight(M mob);
    abstract double enemyY(M mob);
    abstract double surface(W w, P p);
    abstract void jumpNow(BoryaEntity who);
    abstract void clear(W w, BoryaEntity who, P cell);
    abstract boolean owns(BoryaEntity who, P cell);
    abstract void lift(BoryaEntity who, P p);
    abstract boolean dig(BoryaEntity who, W w, P p);
    abstract void look(BoryaEntity who, P under);

    static final int ABOVE_ZOMBIE = 3;
    static final int NOT_HIGHER = 5;
    static final int PUT_UNDER = 12;
    static final int PAUSE = 4;
    static final int NOT_ON_PREP_GROUND = 20;
    static final double ON_PREP_PILLAR = 0.8;
    P lower;
    int height;
    private Object dimension;
    private final java.util.Map<P, S> placed = new java.util.HashMap<>();
    final List<P> block2 = new ArrayList<>();
    boolean willSay;
    private P jumpWith;
    private long jumpIn;
    private long pauseTo;
    private int notOnPrepGround;

    boolean prepare(BoryaEntity who, W world3, M enemy, int requested) {
        if (ErrandWorld.wet(who) || who.isInLava()) return false;
        P base = feet(who);
        if (enemy != null) {
            for (int i = 0; i < 3 && empty(world3, down(base)); i++) base = down(base);
            double high = Math.max(enemyY(enemy), stair(world3, base, enemy));
            requested = Math.max(3, (int)Math.ceil(high + 3.0 - y(base) - 0.01));
            if (requested > 5) return false;
        }
        if (requested <= 0 || Burrow.block(who) < requested) return false;
        S foot = state(world3, base);
        if (!air(foot) && !soft(foot)) return false;
        for (int i = 1; i <= requested + (int)Math.ceil(size(who)); i++) {
            if (!empty(world3, up(base, i))) return false;
        }
        lower = freeze(base);
        height = requested;
        dimension = dimension(world3);
        return true;
    }

    private double stair(W world3, P lower, M offFrom) {
        int growth = Math.max(1, (int)Math.ceil(enemyHeight(offFrom)));
        double top = Double.NEGATIVE_INFINITY;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    P block = beside(lower, dx, dz);
                    double form = surface(world3, block);
                    if (form <= 1.0) {
                        boolean gettingUp = true;

                        for (int i = 1; i <= growth && gettingUp; i++) {
                            P above = up(block, i);
                            gettingUp = empty(world3, above);
                        }

                        if (gettingUp) {
                            top = Math.max(top, y(block) + form);
                        }
                    }
                }
            }
        }

        return top;
    }

    boolean ready() {
        return this.block2.size() >= this.height && this.jumpWith == null;
    }

    boolean onPrepPillar2(BoryaEntity who) {
        double dx = who.getX() - (x(this.lower) + 0.5);
        double dz = who.getZ() - (z(this.lower) + 0.5);
        double above = who.getY() - y(this.lower);
        return dx * dx + dz * dz <= 0.6400000000000001 && above >= -0.1 && above <= this.block2.size() + 1.5;
    }

    void hold(BoryaEntity who) { center(who, lower); }

    boolean building3(BoryaEntity who, W world3) {
        if (!present(who, world3) || dimension(world3) != this.dimension) return false;
        long now2 = MinePort.now(who);
        if (this.jumpWith != null) {
            return this.jump(who, world3, now2);
        }

        this.hold(who);
        if (now2 >= this.pauseTo && (grounded(who) || this.notOnPrepGround++ >= 20)) {
            this.notOnPrepGround = 0;
            P feet = feet(who);
            int growth = (int)Math.ceil(size(who));

            for (int i = 1; i <= growth; i++) {
                P above = up(feet, i);
                if (!empty(world3, above)) {
                    McFriend.LOGGER.info("Боря: столб от зомби — над головой {}", block(state(world3, above)));
                    return false;
                }
            }

            if (Burrow.block(who) == 0) {
                McFriend.LOGGER.info("Боря: столб от зомби — блоки кончились на {}", this.block2.size());
                return false;
            } else {
                who.stop();
                jumpNow(who);
                this.jumpWith = freeze(feet);
                this.jumpIn = now2;
                return true;
            }
        } else {
            return true;
        }
    }

    private boolean jump(BoryaEntity who, W world3, long now2) {
        P cell = this.jumpWith;
        center(who, cell);
        boolean higher = who.getY() >= y(cell) + 1.0;
        if (!higher && now2 - this.jumpIn <= 12L) {
            return true;
        }

        this.jumpWith = null;
        S inFeet = state(world3, cell);
        if (!air(inFeet) && soft(inFeet)) {
            clear(world3, who, cell);
        }

        if (air(state(world3, cell)) && place(who, world3, cell)) {
            if (!owns(who, cell)) return false;
            this.block2.add(freeze(cell));
            this.placed.put(freeze(cell), state(world3, cell));
            McFriend.LOGGER
                .info(
                    "Боря: столб от зомби — блок {} из {} в {} ({})",
                    new Object[]{this.block2.size(), this.height, label(cell), higher ? "в прыжке" : "подставил"}
                );
            if (!higher) {
                lift(who, cell);
            }

            this.pauseTo = now2 + 4L;
            return true;
        } else {
            McFriend.LOGGER.info("Боря: столб от зомби — не поставил в {} ({})", label(cell), block(state(world3, cell)));
            return false;
        }
    }

    boolean takesApart(BoryaEntity who, W world3) {
        if (!present(who, world3) || dimension(world3) != this.dimension) return true;
        this.block2.removeIf(b -> state(world3, b) != this.placed.get(b));
        if (this.block2.isEmpty()) {
            return true;
        }

        if (!grounded(who)) {
            return false;
        }

        P under = down(feet(who));
        int i = this.block2.indexOf(under);
        if (i < 0) {
            McFriend.LOGGER.info("Боря: столб от зомби — стою не на нём, {} блоков осталось", this.block2.size());
            this.block2.clear();
            return true;
        }

        this.hold(who);
        if (dig(who, world3, under)) {
            this.block2.remove(i);
        }

        look(who, under);
        return this.block2.isEmpty();
    }
}
