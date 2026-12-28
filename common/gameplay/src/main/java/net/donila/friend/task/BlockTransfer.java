package net.donila.friend.task;

import net.donila.friend.entity.BoryaSack;

/** Only remove the quantity actually accepted. Keep equipped tools out of the deposit path. */
abstract class BlockTransfer<C, S> {
    abstract C inventory(BoryaSack sack);
    abstract int size(C box);
    abstract S get(C box, int slot);
    abstract int count(S item);
    abstract int limit(S item);
    abstract boolean block(S item);
    abstract S copy(S item, int count);
    abstract S add(BoryaSack sack, S item);
    abstract S store(C box, S item);
    abstract void remove(C box, int slot, S item, int count);
    abstract void dirty(C box);

    final boolean accepts(C box, boolean deposit) {
        if (box == null) return false;
        for (int i = 0; i < size(box); i++) {
            S item = get(box, i);
            if (deposit ? count(item) == 0 || block(item) && count(item) < limit(item) : block(item)) return true;
        }
        return false;
    }

    final int move(C box, BoryaSack sack, boolean take, int requested) {
        C source = take ? box : inventory(sack);
        int slots = take ? size(box) : BoryaSack.USUALLY2;
        int moved = 0;
        for (int i = 0; i < slots && moved < requested; i++) {
            S item = get(source, i);
            if (!block(item)) continue;
            int amount = Math.min(count(item), requested - moved);
            S offered = copy(item, amount);
            int left = count(take ? add(sack, offered) : store(box, offered));
            remove(source, i, item, amount - left);
            moved += amount - left;
            if (left > 0) break;
        }
        if (!take) dirty(source);
        dirty(box);
        if (take) sack.collectMoreBlock();
        return moved;
    }
}
