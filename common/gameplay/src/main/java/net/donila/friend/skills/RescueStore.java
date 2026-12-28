package net.donila.friend.skills;
import java.util.function.Predicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.List;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/** Insert in slot order and never count the companion's existing items as rescued loot. */
abstract class RescueStore<C, S> {
    abstract int size(C store);
    abstract S get(C store, int slot);
    abstract void set(C store, int slot, S item);
    abstract S copy(S item);
    abstract int count(S item);
    abstract int limit(S item);
    abstract boolean compatible(S first, S second);
    abstract S split(S item, int amount);
    abstract void increase(S item, int amount);
    abstract void decrease(S item, int amount);
    abstract void changed(C store);
    abstract S emptyStack();

    final boolean empty(C store) {
        for (int i = 0; i < size(store); i++) if (count(get(store, i)) > 0) return false;
        return true;
    }

    final boolean space(C store, S incoming) {
        for (int i = 0; i < size(store); i++) {
            S there = get(store, i);
            if (count(there) == 0 || compatible(there, incoming) && count(there) < limit(there)) return true;
        }
        return false;
    }

    final S insert(C store, S incoming) {
        S rest = copy(incoming);
        for (int i = 0; i < size(store) && count(rest) > 0; i++) {
            S there = get(store, i);
            if (count(there) == 0) {
                set(store, i, split(rest, Math.min(count(rest), limit(rest))));
            } else if (compatible(there, rest)) {
                int moved = Math.min(count(rest), limit(there) - count(there));
                if (moved <= 0) continue;
                increase(there, moved);
                decrease(rest, moved);
            }
        }
        changed(store);
        return rest;
    }

    final void release(C store, Predicate<S> drop) {
        for (int i = 0; i < size(store); i++) {
            S item = get(store, i);
            if (count(item) > 0 && drop.test(copy(item))) set(store, i, emptyStack());
        }
    }

    /** Prefer empty containers. Remember only one occupied fallback for the remaining items. */
    final <P> S stash(Iterable<P> positions, java.util.function.Function<P, C> inspect, S stack) {
        S remaining = copy(stack);
        C fallback = null;
        for (P pos : positions) {
            C box = inspect.apply(pos);
            if (box == null) continue;
            if (empty(box)) {
                remaining = insert(box, remaining);
                if (count(remaining) == 0) return emptyStack();
            } else if (fallback == null && space(box, remaining)) {
                fallback = box;
            }
        }
        return fallback != null && count(remaining) > 0 ? insert(fallback, remaining) : remaining;
    }

    /** Bag slots can also contain the companion’s own items. Credit only the
     * increase caused by rescue and debit only the recorded, matching quantity. */
    static final class Marks<S> {
        final Map<Integer,S> amounts = new HashMap<>();
        final List<Integer> slots = new ArrayList<>();
    }

    private S portion(S source, int n) {
        S item = copy(source);
        decrease(item, count(item) - n);
        return item;
    }

    private int quantity(Marks<S> marks, int slot, S item) {
        S expected = marks.amounts.get(slot);
        if (expected == null || !compatible(expected, item)) return 0;
        return Math.min(count(expected), count(item));
    }

    final S credit(C bag, Marks<S> marks, S incoming, Function<S,S> insert) {
        int[] before = new int[size(bag)];
        for (int i = 0; i < before.length; i++) {
            S current = get(bag, i);
            if (compatible(current, incoming)) before[i] = count(current);
        }
        S left = insert.apply(copy(incoming));
        int remaining = count(incoming) - count(left);
        for (int i = 0; i < before.length && remaining > 0; i++) {
            S current = get(bag, i);
            if (!compatible(current, incoming)) continue;
            int delta = Math.min(remaining, count(current) - before[i]);
            if (delta <= 0) continue;
            int previous = Math.min(quantity(marks, i, current), before[i]);
            marks.amounts.put(i, portion(current, previous + delta));
            if (!marks.slots.contains(i)) marks.slots.add(i);
            remaining -= delta;
        }
        return left;
    }

    final void restore(C bag, Marks<S> marks, int[] slots, boolean legacy) {
        for (int slot : slots) {
            if (slot < 0 || slot >= size(bag) || marks.slots.contains(slot)) continue;
            // Old saves only marked a slot. Snapshot once before any new insertions.
            if (legacy && count(get(bag, slot)) > 0) marks.amounts.put(slot, copy(get(bag, slot)));
            if (marks.amounts.containsKey(slot)) marks.slots.add(slot);
        }
    }

    final String stashMarked(C bag, Marks<S> marks, Function<S,S> store, String notice) {
        List<Integer> leftover = new ArrayList<>();
        boolean storedAny = false;
        for (int slot : new ArrayList<>(marks.slots)) {
            S stack = get(bag, slot);
            int amount = quantity(marks, slot, stack);
            if (amount <= 0) continue;
            S remain = store.apply(portion(stack, amount));
            if (count(remain) < amount) storedAny = true;
            decrease(stack, amount - count(remain));
            changed(bag);
            if (count(remain) > 0) {
                leftover.add(slot);
                marks.amounts.put(slot, copy(remain));
            }
        }
        marks.slots.clear();
        marks.slots.addAll(leftover);
        marks.amounts.keySet().retainAll(leftover);
        if (leftover.isEmpty()) return storedAny ? "chest" : notice;
        return storedAny ? "partial" : "bag";
    }

    final boolean giveMarked(C bag, Marks<S> marks, int slot, Consumer<S> insert, Predicate<S> drop) {
        S stack = get(bag, slot);
        int amount = quantity(marks, slot, stack);
        if (amount > 0) {
            S rescued = split(stack, amount);
            insert.accept(rescued);
            if (count(rescued) > 0 && !drop.test(rescued)) {
                increase(stack, count(rescued));
                marks.amounts.put(slot, copy(rescued));
                return count(rescued) < amount;
            }
        }
        marks.slots.remove(Integer.valueOf(slot));
        marks.amounts.remove(slot);
        return amount > 0;
    }

    final boolean giveSeparate(C store, int slot, Consumer<S> insert) {
        S stack = get(store, slot);
        int before = count(stack);
        if (before == 0) return false;
        insert.accept(stack);
        return count(stack) < before;
    }
}
