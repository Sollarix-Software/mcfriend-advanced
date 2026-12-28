package net.donila.friend.task;

import java.util.List;

/** Merge into existing stacks before spending a free slot. Keep everything that does not fit. */
abstract class OrderDelivery<C, S> {
    abstract int size(C inventory);
    abstract S get(C inventory, int slot);
    abstract boolean empty(S item);
    abstract boolean same(S a, S b);
    abstract int limit(S item);
    abstract int count(S item);
    abstract void merge(S present, S item, int amount);
    abstract void fill(C inventory, int slot, S item, int amount);

    final void give(C inventory, List<S> items) {
        int slots = Math.min(36, size(inventory));
        for (S item : items) {
            for (int pass = 0; pass < 2 && !empty(item); pass++) {
                for (int slot = 0; slot < slots && !empty(item); slot++) {
                    S present = get(inventory, slot);
                    if (pass == 0 && !empty(present) && same(present, item)) {
                        int move = Math.min(count(item), limit(present) - count(present));
                        if (move > 0) merge(present, item, move);
                    } else if (pass == 1 && empty(present)) {
                        fill(inventory, slot, item, limit(item));
                    }
                }
            }
        }
        items.removeIf(this::empty);
    }
}
