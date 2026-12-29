package net.donila.friend.box;
import java.util.function.Predicate;

/** Chest operations preserve slot order, components and per-container stack limits. */
abstract class StorageMoves<C, S> {
    static int limit(int item, int container) {
        return Math.max(0, Math.min(item, container));
    }

    abstract int size(C box);
    abstract S get(C box, int slot);
    abstract int count(S stack);
    abstract int capacity(C box, S stack);
    abstract boolean accepts(C box, int slot, S item);
    abstract boolean compatible(S first, S second);
    abstract S copy(S stack, int amount);
    abstract void set(C box, int slot, S stack);
    abstract void add(S stack, int amount);
    abstract void changed(C box);

    final int matching(C box, Predicate<S> fits, boolean first) {
        if (box == null) return 0;
        int total = 0;
        for (int i = 0; i < size(box); i++) {
            S stack = get(box, i);
            int amount = count(stack);
            if (amount > 0 && fits.test(stack)) {
                if (first) return amount;
                total += amount;
            }
        }
        return total;
    }

    final int move(C from, C into, Predicate<S> fits, int limit, boolean oneStack) {
        if (from == null || into == null || from == into || limit <= 0) return 0;
        int moved = 0;
        for (int slot = 0; slot < size(from) && moved < limit; slot++) {
            S stack = get(from, slot);
            if (count(stack) == 0 || !fits.test(stack)) continue;
            int amount = Math.min(count(stack), limit - moved);
            int placed = insert(into, stack, amount);
            if (placed == 0) {
                if (oneStack) continue;
                break;
            }
            add(stack, -placed);
            set(from, slot, stack);
            moved += placed;
            if (oneStack) break;
        }
        if (moved > 0) {
            changed(from);
            changed(into);
        }
        return moved;
    }

    private int insert(C box, S incoming, int amount) {
        int left = amount;
        for (int pass = 0; pass <= 1; pass++) {
            for (int i = 0; i < size(box) && left > 0; i++) {
                S stack = get(box, i);
                if (pass == 0) {
                    if (count(stack) == 0 || !compatible(stack, incoming)) continue;
                    int put = Math.min(left, capacity(box, stack) - count(stack));
                    if (put <= 0) continue;
                    add(stack, put);
                    set(box, i, stack);
                    left -= put;
                } else if (count(stack) == 0 && accepts(box, i, copy(incoming, 1))) {
                    int put = Math.min(left, capacity(box, incoming));
                    if (put <= 0) continue;
                    set(box, i, copy(incoming, put));
                    left -= put;
                }
            }
        }
        return amount - left;
    }
}
