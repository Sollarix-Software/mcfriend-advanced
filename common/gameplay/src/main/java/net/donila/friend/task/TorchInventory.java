package net.donila.friend.task;

/** Stage only accessible slots. Prefer spending an exact stack to make room for the result. */
abstract class TorchInventory extends TorchBatch {
    abstract int size();
    abstract void copySlot(int slot);
    abstract int amount(int slot);
    abstract Part ingredient(int slot);
    abstract void updateSlot(int slot);
    abstract void changed();

    final void stage() {
        for (int i = 0; i < size(); i++) copySlot(i);
    }

    @Override final int find(Part part, int amount) {
        int found = -1;
        for (int i = 0; i < size(); i++) {
            int n = amount(i);
            if (n < amount || ingredient(i) != part) continue;
            if (n == amount) return i;
            if (found < 0) found = i;
        }
        return found;
    }

    @Override final void commit() {
        for (int i = 0; i < size(); i++) updateSlot(i);
        changed();
    }
}
