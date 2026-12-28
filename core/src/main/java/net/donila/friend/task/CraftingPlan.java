package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Bounded recipe search. Branches share untouched stacks and copy a stack before consuming it. */
abstract class CraftingPlan<I, S, R, A, D, T extends CraftingPlan.Operation<S>> {
    private static final int SEARCH_LIMIT = 1024;
    private static final int MAX_DEPTH = 12;

    interface Operation<S> {
        S output();
        List<S> remainders();
        int heat();
    }

    protected abstract List<R> options(I item);
    protected abstract List<A> ingredients(R recipe);
    protected abstract boolean blank(A ingredient);
    protected abstract Iterable<S> candidates(A ingredient);
    protected abstract boolean accepts(A ingredient, S stack);
    protected abstract boolean equivalent(S other, S stack);
    protected abstract I itemOf(S stack);
    protected abstract boolean empty(S stack);
    protected abstract S emptySlot();
    protected abstract S copy(S stack);
    protected abstract S splitOne(S stack);
    protected abstract D debit(int slot, S stack);
    protected abstract int duration(S stack);
    protected abstract S fuelRemainder(S unit);
    protected abstract T assemble(R recipe, State state, List<D> debits, List<S> inputs, boolean target);

    protected final class State {
        private final List<S> stock;
        private T first;
        private int heat;

        private State(List<S> stock, T first, int heat) {
            this.stock = stock;
            this.first = first;
            this.heat = heat;
        }

        public int heat() { return heat; }

        private State copy() {
            return new State(new ArrayList<>(stock), first, heat);
        }
    }

    private final Set<I> path = new HashSet<>();
    private int budget;
    protected I missing;
    protected boolean fuelMissing;

    protected final T first(I item, List<S> stock, int heat) {
        missing = null;
        fuelMissing = false;
        budget = SEARCH_LIMIT;
        State result = make(item, new State(stock, null, heat), true);
        return result == null ? null : result.first;
    }

    private State make(I item, State state, boolean target) {
        if (--budget < 0 || path.size() >= MAX_DEPTH || !path.add(item)) {
            return null;
        }
        try {
            for (R holder : options(item)) {
                if (--budget < 0) break;
                List<A> ingredients = ingredients(holder);
                State next = fill(item, holder, ingredients, state, Collections.emptyList(), Collections.emptyList(), target);
                if (next != null) return next;
            }
            if (missing == null) missing = item;
            return null;
        } finally {
            path.remove(item);
        }
    }

    private State fill(I item, R holder, List<A> ingredients,
                       State state, List<D> debits, List<S> inputs, boolean target) {
        if (--budget < 0) return null;
        int index = inputs.size();
        if (index == ingredients.size()) {
            State next = state.copy();
            T step = assemble(holder, next, new ArrayList<>(debits), new ArrayList<>(inputs), target);
            if (step == null || itemOf(step.output()) != item) return null;
            if (next.first == null) next.first = step;
            next.stock.add(step.output());
            for (S remainder : step.remainders()) next.stock.add(remainder);
            next.heat = step.heat();
            return next;
        }

        A ingredient = ingredients.get(index);
        if (blank(ingredient)) {
            List<S> nextInputs = new ArrayList<>(inputs);
            nextInputs.add(emptySlot());
            return fill(item, holder, ingredients, state, debits, nextInputs, target);
        }

        // Slot order prefers the order's own intermediates, then the bag and then home storage.
        List<S> tried = new ArrayList<>();
        for (int slot = 0; slot < state.stock.size() && budget > 0; slot++) {
            S stack = state.stock.get(slot);
            if (empty(stack) || !accepts(ingredient, stack)
                || tried.stream().anyMatch(other -> equivalent(other, stack))) continue;
            tried.add(stack);
            State next = withInput(item, holder, ingredients, state, debits, inputs, target, slot);
            if (next != null) return next;
        }
        for (S candidate : candidates(ingredient)) {
            if (budget <= 0) break;
            if (path.contains(itemOf(candidate))) continue;
            if (missing == null) missing = itemOf(candidate);
            State made = make(itemOf(candidate), state, false);
            if (made == null) continue;
            int slot = find(made, ingredient, state.stock.size());
            if (slot < 0) continue;
            State next = withInput(item, holder, ingredients, made, debits, inputs, target, slot);
            if (next != null) return next;
        }
        return null;
    }

    private State withInput(I item, R holder, List<A> ingredients,
                            State state, List<D> debits, List<S> inputs, boolean target, int slot) {
        State next = state.copy();
        List<D> nextDebits = new ArrayList<>(debits);
        List<S> nextInputs = new ArrayList<>(inputs);
        nextInputs.add(take(next, slot, nextDebits));
        return fill(item, holder, ingredients, next, nextDebits, nextInputs, target);
    }

    /** Return leftover heat, or -1 if this branch cannot run the furnace. */
    protected final int burn(State state, List<D> debits, List<S> remainders, int ticks) {
        long heat = state.heat;
        while (heat < ticks) {
            if (--budget < 0) return -1;
            int fuel = -1;
            int best = 0;
            for (int i = 0; i < state.stock.size(); i++) {
                S stack = state.stock.get(i);
                int burns = empty(stack) ? 0 : duration(stack);
                if (burns > best) {
                    best = burns;
                    fuel = i;
                }
            }
            if (fuel < 0) {
                fuelMissing = true;
                return -1;
            }
            S remainder = fuelRemainder(take(state, fuel, debits));
            if (remainder != null && !empty(remainder)) remainders.add(remainder);
            heat += best;
        }
        return (int) (heat - ticks);
    }

    private int find(State state, A ingredient, int firstSlot) {
        for (int i = firstSlot; i < state.stock.size(); i++) {
            S stack = state.stock.get(i);
            if (!empty(stack) && accepts(ingredient, stack)) return i;
        }
        return -1;
    }

    private S take(State state, int slot, List<D> debits) {
        S remaining = copy(state.stock.get(slot));
        S unit = splitOne(remaining);
        state.stock.set(slot, remaining);
        debits.add(debit(slot, copy(unit)));
        return unit;
    }
}
