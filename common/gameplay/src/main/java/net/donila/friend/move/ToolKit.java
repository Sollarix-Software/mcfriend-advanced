package net.donila.friend.move;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntFunction;
import java.util.function.Predicate;

/** Each path search scores an immutable snapshot, never the live inventory. */
public abstract class ToolKit<S, B> {
    private final List<S> kit = new ArrayList<>();
    private final Map<B, S> memory = new ConcurrentHashMap<>();
    private final double efficiency;

    ToolKit(double efficiency) { this.efficiency = efficiency; }

    final void collect(S hand, int slots, IntFunction<S> item, Predicate<S> may) {
        if (may.test(hand)) add(hand);
        for (int i = 0; i < slots; i++) {
            S stack = item.apply(i);
            if (may.test(stack)) add(stack);
        }
    }

    final void add(S stack) {
        if (stack == null || empty(stack)) return;
        for (S had : kit) {
            if (same(had, stack)) return;
        }
        kit.add(copy(stack));
    }

    abstract boolean empty(S stack);
    abstract boolean same(S a, S b);
    abstract S copy(S stack);
    abstract S bare();
    abstract boolean mines(B state, S tool);
    abstract double cost(B state, S tool, double efficiency);
    abstract Object item(S stack);

    public S best(B state) {
        if (this.kit.isEmpty()) {
            return bare();
        }

        S known = this.memory.get(state);
        if (known != null) {
            return known;
        }

        S pick = bare();
        double cheapest = cost(state, bare(), this.efficiency);
        boolean mines2 = mines(state, bare());

        for (S stack : this.kit) {
            double price = cost(state, stack, this.efficiency);
            boolean withMines = mines(state, stack);
            if (Breaking.bestForMines(withMines, price, mines2, cheapest)) {
                cheapest = price;
                pick = stack;
                mines2 = withMines;
            }
        }

        this.memory.put(state, pick);
        return pick;
    }

    public boolean isEmpty() {
        return this.kit.isEmpty();
    }

    public int size() {
        return this.kit.size();
    }

    @Override
    public String toString() {
        if (this.kit.isEmpty()) {
            return "набор пуст";
        }

        StringBuilder sb = new StringBuilder("набор из " + this.kit.size() + ": ");

        for (int i = 0; i < this.kit.size(); i++) {
            sb.append(i == 0 ? "" : ", ").append(item(this.kit.get(i)));
        }

        return sb.toString();
    }
}
