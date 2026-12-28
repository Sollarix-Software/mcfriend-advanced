package net.donila.friend.task;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.move.Breaking;

/** Preserve progress per task and only spend a block after placement succeeds. */
abstract class BurrowBlocks<W,P,F,S,T> {
    private final Map<Object, Move> MOVE = new WeakHashMap<>();
    private final class Move { P where; double made; int swing; }

    abstract S state(W w,P p);
    abstract boolean air(S s);
    abstract boolean dryState(S s);
    abstract boolean soft(S s);
    abstract boolean solid(W w,P p,S s);
    abstract boolean blockEntity(W w,P p);
    abstract boolean dryCell(W w,P p);
    abstract P next(P p,F d);
    abstract F[] directions();
    abstract boolean occupied(W w,P p,BoryaEntity who);
    abstract double ticks(W w,P p,S s,T tool);
    abstract double speed(S s,T t);
    abstract boolean mines(S s,T t);
    abstract boolean toolRequired(S s);
    abstract boolean correct(T t,S s);
    abstract boolean usable(T t);
    abstract T item(S s);
    abstract T main(BoryaEntity who);
    abstract int size(BoryaEntity who);
    abstract T slot(BoryaEntity who,int i);
    abstract int count(T t);
    abstract float hardness(W w,P p,S s);
    abstract void select(BoryaEntity who,S s);
    abstract void face(BoryaEntity who,P p);
    abstract void hit(BoryaEntity who,W world3,P where,S s);
    abstract double duration(W w,P p,S s,BoryaEntity who);
    abstract void cracks(BoryaEntity who,W w,P p,int stage);
    abstract boolean remove(BoryaEntity who,W w,P p);
    abstract void back(BoryaEntity who,P p);
    abstract boolean missing(T t);
    abstract T none();
    abstract S asBlock(T t);
    abstract boolean set(W w,P p,S s);
    abstract void remember(BoryaEntity who,P where,S s);
    abstract void placed(BoryaEntity who,W world3,P where,S s);
    abstract void spend(T stack);

    boolean nobody(W world3, BoryaEntity who, List<P> where) {
        for (P p : where) {
            if (occupied(world3,p,who)) {
                return false;
            }
        }

        return true;
    }

    boolean empty(W world3, P p) {
        S s = state(world3, p);
        return dryState(s) && (air(s) || soft(s));
    }

    boolean hard(W world3, List<P> where) {
        for (P p : where) {
            S s = state(world3, p);
            if (!dryState(s) || !solid(world3,p,s)) {
                return false;
            }
        }

        return true;
    }

    boolean dry(W world3, List<P> where) {
        for (P p : where) {
            for (F d : directions()) {
                if (!dryCell(world3,next(p,d))) {
                    return false;
                }
            }
        }

        return true;
    }

    double time(BoryaEntity who, W world3, List<P> where) {
        double all2 = 0.0;

        for (P p : where) {
            S s = state(world3, p);
            if (air(s) || blockEntity(world3,p) || !solid(world3,p,s)) {
                return -1.0;
            }

            double tick2 = ticks(world3, p, s, bestFor(who, s));
            if (tick2 > 60.0) {
                return -1.0;
            }

            all2 += tick2;
        }

        return all2;
    }

    T bestFor(BoryaEntity who, S s) {
        T better = main(who);
        double cheaper = speed(s, better);
        boolean mines2 = mines(s, better);

        for (int i = 0; i < size(who); i++) {
            T with = slot(who,i);
            double price = speed(s, with);
            boolean withMines = mines(s, with);
            if (Breaking.bestForMines(withMines, price, mines2, cheaper)) {
                cheaper = price;
                better = with;
                mines2 = withMines;
            }
        }

        return better;
    }

    int willDrop(BoryaEntity who, W world3, List<P> where) {
        int all2 = 0;

        for (P p : where) {
            S s = state(world3, p);
            T than = bestFor(who, s);
            if ((!toolRequired(s) || correct(than,s)) && usable(item(s))) {
                all2++;
            }
        }

        return all2;
    }

    int block(BoryaEntity who) {
        int all2 = usable(main(who)) ? count(main(who)) : 0;

        for (int i = 0; i < size(who); i++) {
            T with = slot(who,i);
            if (usable(with)) {
                all2 += count(with);
            }
        }

        return all2;
    }

    boolean diggingOut(BoryaEntity who, W world3, P where, Object whose) {
        S s = state(world3, where);
        if (!air(s) && !(hardness(world3,where,s) < 0.0F)) {
            Move move2 = move22(whose);
            if (!where.equals(move2.where)) {
                move2.where = where;
                move2.made = 0.0;
                move2.swing = 0;
                select(who,s);
            }

            face(who, where);
            if (move2.swing++ % 6 == 0) hit(who, world3, where, s);

            double tick2 = Math.max(1.0, duration(world3, where, s, who));
            move2.made += 1.0 / tick2;
            cracks(who,world3,where, Math.min(9, (int)(move2.made * 10.0)));
            if (move2.made < 1.0) {
                return false;
            }

            cracks(who,world3,where, -1);
            if (!remove(who,world3,where)) return false;
            back(who,where);
            move2.where = null;
            return true;
        } else {
            cracks(who,world3,where, -1);
            return true;
        }
    }

    Move move22(Object whose) {
        return MOVE.computeIfAbsent(whose, toward -> new Move());
    }

    boolean setDown2(BoryaEntity who, W world3, P where) {
        T than = usable(main(who)) ? main(who) : none();
        if (missing(than) && who.bag() instanceof BoryaSack) {
            ((BoryaSack)who.bag()).completeBlock();

            for (int i : BoryaSack.BLOCK) {
                if (missing(than) && usable(slot(who,i))) {
                    than = slot(who,i);
                }
            }
        }

        for (int i = 0; missing(than) && i < size(who); i++) {
            if (usable(slot(who,i))) {
                than = slot(who,i);
            }
        }

        if (missing(than)) {
            return false;
        }

        S s = asBlock(than);
        if (!set(world3,where,s)) return false;
        remember(who, where, s);
        placed(who, world3, where, s);
        face(who, where);
        spend(than);
        return true;
    }

}
