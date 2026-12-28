package net.donila.friend.entity;

import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

/** First valid entry wins. Never let insertion relocate items or truncate a saved stack. */
final class SavedBag {
    static final String ITEMS = "Мешок";
    static final String SLOT = "Место";
    static final String RECOVERY = "МешокВосстановление";

    private SavedBag() {}

    static <N, S> void restore(int slots, int count, IntFunction<N> read, ToIntFunction<N> index,
                             Function<N, S> decode, BiPredicate<Integer, S> fits,
                             BiConsumer<Integer, S> place, Consumer<N> preserve) {
        boolean[] seen = new boolean[slots];
        for (int i = 0; i < count; i++) {
            N entry = read.apply(i);
            int slot = index.applyAsInt(entry);
            if (slot < 0 || slot >= slots || seen[slot]) {
                preserve.accept(entry);
                continue;
            }
            S stack;
            try {
                stack = decode.apply(entry);
            } catch (RuntimeException invalid) {
                preserve.accept(entry);
                continue;
            }
            if (!fits.test(slot, stack)) {
                preserve.accept(entry);
                continue;
            }
            place.accept(slot, stack);
            seen[slot] = true;
        }
    }
}
