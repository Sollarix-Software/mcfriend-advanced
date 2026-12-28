package net.donila.friend.food;

import java.util.function.Predicate;

/** Select and consume a single portion in slot order, preserving the original stack identity. */
public abstract class Rations<B, S> {
    protected abstract S empty();
    protected abstract int size(B bag);
    protected abstract S get(B bag, int slot);
    protected abstract boolean edible(S stack);
    protected abstract double nutrition(S stack);
    protected abstract int count(S stack);
    protected abstract boolean consumeLast(S stack);
    protected abstract void clear(B bag, int slot);
    protected abstract void changed(B bag);

    public final S choose(B bag, double room, boolean smallest) {
        return choose(bag, room, smallest, this::edible);
    }

    public final double stock(B bag, Predicate<S> allowed) {
        double total = 0;
        for (int i = 0; i < size(bag); i++) {
            S stack = get(bag, i);
            if (allowed.test(stack)) total += nutrition(stack) * count(stack);
        }
        return total;
    }

    public final S choose(B bag, double room, boolean smallest, Predicate<S> allowed) {
        S result = empty();
        if (bag == null || room <= 0) return result;
        double selected = smallest ? Double.MAX_VALUE : 0;
        for (int i = 0; i < size(bag); i++) {
            S stack = get(bag, i);
            if (!allowed.test(stack)) continue;
            double value = nutrition(stack);
            if (value <= room && (smallest ? value < selected : value > selected)) {
                result = stack;
                selected = value;
            }
        }
        return result;
    }

    public final double eat(B bag, S stack) {
        if (bag == null || !edible(stack)) return 0;
        double value = nutrition(stack);
        if (consumeLast(stack)) {
            for (int i = 0; i < size(bag); i++) {
                if (get(bag, i) == stack) {
                    clear(bag, i);
                    break;
                }
            }
        }
        changed(bag);
        return value;
    }
}
