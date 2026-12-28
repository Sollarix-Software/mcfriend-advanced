package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.wood.Request;

/** Log and sapling stacks shared by the forest, grove and player deliveries. */
abstract class TimberSupplies<C, I, U, E> {
    abstract C bag(BoryaEntity who);
    abstract int size(C bag);
    abstract I get(C bag, int index);
    abstract void set(C bag, int index, I stack);
    abstract void changed(C bag);
    abstract I hand(BoryaEntity who);
    abstract void hand(BoryaEntity who, I stack);
    abstract I empty();
    abstract boolean empty(I stack);
    abstract int count(I stack);
    abstract int limit(I stack);
    abstract I split(I stack, int n);
    abstract I copy(I stack);
    abstract I stow(BoryaEntity who, I stack);
    abstract void drop(BoryaEntity who, I stack);
    abstract boolean same(I a, I b);
    abstract boolean log(I stack);
    abstract boolean stick(I stack);
    abstract boolean wood(I stack);
    abstract boolean placeable(I stack);
    abstract boolean seed(I stack);
    abstract boolean taggedSapling(I stack);
    abstract boolean apple(I stack);
    abstract boolean plainStick(I stack);
    abstract boolean tool(I stack);
    abstract boolean food(I stack);

    final boolean fallen(I stack) {
        return seed(stack) || log(stack) || taggedSapling(stack) || apple(stack) || plainStick(stack);
    }

    final boolean useful(I stack) {
        return tool(stack) || food(stack);
    }
    abstract boolean fits(U you, I stack);
    abstract E underFeet(BoryaEntity who, I stack, U you);
    abstract E up(BoryaEntity who, I stack, U you);
    abstract int tier(I stack);
    abstract boolean allowed(I stack);
    abstract I best(BoryaEntity who);
    abstract boolean sapling(I stack);
    abstract boolean darkOak(I stack);
    abstract int transfer(C from, C to, Predicate<I> what, int n);
    abstract int takeSaplings(C from, C to, I stack, int n);

    int returnNotCan(BoryaEntity who, U you) {
        C sack = bag(who);
        int returned = 0;

        for (int i = 0; i < size(sack); i++) {
            I s = get(sack, i);
            if (tier(s) > 0 && !allowed(s)) {
                set(sack, i, empty());
                underFeet(who, s, you);
                returned++;
            }
        }

        I inHand = hand(who);
        if (tier(inHand) > 0 && !allowed(inHand)) {
            hand(who, empty());
            underFeet(who, inHand, you);
            returned++;
        }

        return returned;
    }

    void byTakeAxe(BoryaEntity who) {
        I inHand = hand(who);
        if (tier(inHand) > 0) {
            hand(who, stow(who, inHand));
        }
    }

    List<I> deferredOwn(BoryaEntity who, Request r2) {
        List<I> deferred2 = new ArrayList<>();
        deferred3(bag(who), this::wood, LoggingTask.ownLog(r2), deferred2);
        deferred3(bag(who), this::stick, LoggingTask.ownStick(r2), deferred2);
        return deferred2;
    }

    void deferred3(C sack, Predicate<I> what, int howMany, List<I> whereTo) {
        int remained = howMany;

        for (int i = size(sack) - 1; i >= 0 && remained > 0; i--) {
            I s = get(sack, i);
            if (!empty(s) && what.test(s)) {
                int take2 = Math.min(remained, count(s));
                whereTo.add(split(s, take2));
                remained -= take2;
            }
        }

        changed(sack);
    }

    void returnOwn(BoryaEntity who, List<I> deferred2) {
        for (I s : deferred2) {
            I remainder = stow(who, s);
            if (!empty(remainder)) {
                drop(who, remainder);
            }
        }
    }

    int carryYour(BoryaEntity who, Request r2) {
        int log = 0;
        int stick = 0;
        int other = 0;
        C sack = bag(who);

        for (int i = 0; i < size(sack); i++) {
            I s = get(sack, i);
            if (!empty(s) && fallen(s)) {
                if (wood(s)) {
                    log += count(s);
                } else if (stick(s)) {
                    stick += count(s);
                } else {
                    other += count(s);
                }
            }
        }

        return Math.max(0, log - LoggingTask.ownLog(r2)) + Math.max(0, stick - LoggingTask.ownStick(r2)) + other;
    }

    void takeAxe(BoryaEntity who) {
        I inHand = hand(who);
        if (tier(inHand) > 0 && !allowed(inHand)) {
            C sack = bag(who);

            for (int i = 0; i < size(sack); i++) {
                if (empty(get(sack, i))) {
                    set(sack, i, inHand);
                    hand(who, empty());
                    break;
                }
            }
        }

        I best2 = best(who);
        if (!empty(best2) && best2 != hand(who)) {
            C sack = bag(who);

            for (int i = 0; i < size(sack); i++) {
                if (get(sack, i) == best2) {
                    I inHand2 = hand(who);
                    hand(who, best2);
                    set(sack, i, inHand2);
                    return;
                }
            }
        }
    }

    int howManyNotLog(BoryaEntity who) {
        C sack = bag(who);
        int n = 0;

        for (int i = 0; i < size(sack); i++) {
            I s = get(sack, i);
            if (placeable(s) && !log(s)) {
                n += count(s);
            }
        }

        return n;
    }

    boolean fitsWhatCarry(BoryaEntity who, U you) {
        if (carryYour(who, who.firewood()) <= 0) {
            return false;
        }

        for (int i = 0; i < size(bag(who)); i++) {
            I s = get(bag(who), i);
            if (!empty(s) && fallen(s) && fits(you, s)) {
                return true;
            }
        }

        return false;
    }

    boolean existsPlace(C boxN, C sack) {
        for (int j = 0; j < size(sack); j++) {
            I log = get(sack, j);
            if (!empty(log) && log(log)) {
                for (int i = 0; i < size(boxN); i++) {
                    I s = get(boxN, i);
                    if (empty(s) || same(s, log) && count(s) < limit(s)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    I thanPlaces(BoryaEntity who, boolean log2) {
        C sack = bag(who);
        if (log2) {
            for (int i = 0; i < size(sack); i++) {
                if (log(get(sack, i))) {
                    return get(sack, i);
                }
            }
        }

        for (int i = 0; i < size(sack); i++) {
            I s = get(sack, i);
            if (placeable(s) && (log2 || !log(s))) {
                return s;
            }
        }

        return empty();
    }

    int give(BoryaEntity who, Request order, U you, boolean high, List<E> drops) {
        List<I> reserve = deferredOwn(who, order);
        try {
            C sack = bag(who);
            int sent = 0;
            for (int i = 0; i < size(sack); i++) {
                I stack = get(sack, i);
                if (empty(stack) || !fallen(stack)) continue;
                E drop;
                if (high) {
                    drop = up(who, stack, you);
                    if (drop == null) break;
                    set(sack, i, empty());
                } else {
                    stack = copy(stack);
                    set(sack, i, empty());
                    drop = underFeet(who, stack, you);
                }
                sent += count(stack);
                if (drop != null) drops.add(drop);
            }
            return sent;
        } finally {
            returnOwn(who, reserve);
        }
    }

    int deposit(BoryaEntity who, Request order, C chest) {
        List<I> reserve = deferredOwn(who, order);
        try {
            if (chest == null) return 0;
            int logs = transfer(bag(who), chest, this::log, Integer.MAX_VALUE);
            transfer(bag(who), chest, this::fallen, Integer.MAX_VALUE);
            return logs;
        } finally {
            returnOwn(who, reserve);
        }
    }

    int withdraw(BoryaEntity who, Request order, C chest) {
        return chest == null ? 0 : transfer(chest, bag(who), this::log, order.inChest);
    }

    int logs(C chest) {
        if (chest == null) return -1;
        int n = 0;
        for (int i = 0; i < size(chest); i++) {
            I stack = get(chest, i);
            if (log(stack)) n += count(stack);
        }
        return n;
    }

    boolean placeExists(C chest) {
        if (chest == null) return false;
        for (int i = 0; i < size(chest); i++) {
            I stack = get(chest, i);
            if (empty(stack) || sapling(stack) && count(stack) < limit(stack)) return true;
        }
        return false;
    }

    static int seedCount(int available, int cells, boolean dark) {
        int perCell = dark ? 4 : 1;
        return Math.min(available / perCell, cells) * perCell;
    }

    int take2(BoryaEntity who, C chest, int cells) {
        int total = 0;
        for (int i = 0; i < size(chest) && cells > 0; i++) {
            I stack = get(chest, i);
            if (!sapling(stack)) continue;
            boolean dark = darkOak(stack);
            int want = seedCount(count(stack), cells, dark);
            if (want > 0) {
                int n = takeSaplings(chest, bag(who), stack, want);
                total += n;
                cells -= dark ? n / 4 : n;
            }
        }
        changed(chest);
        changed(bag(who));
        return total;
    }
}
