package net.donila.friend.box;

import java.util.function.BiPredicate;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** Prefer the recent source, then matching stacks, then category. Distance breaks ties. */
public final class StockRouting<P> {
    private P best;
    private double distance;
    private int priority = -1;

    public P best() { return best; }

    public static <S> int rank(S item, boolean origin, int size,
                             IntFunction<S> slot, Predicate<S> empty, BiPredicate<S, S> same,
                             ToIntFunction<S> category) {
        int rank = origin ? 3 : 0;
        if (!origin) {
            int kind = category.applyAsInt(item);
            for (int i = 0; i < size; i++) {
                S other = slot.apply(i);
                if (empty.test(other)) continue;
                if (same.test(item, other)) {
                    rank = 2;
                    break;
                }
                if (kind == category.applyAsInt(other)) rank = 1;
            }
        }
        return rank;
    }

    public void consider(P pos, double squaredDistance, int rank) {
        if (rank > priority || rank == priority && squaredDistance < distance) {
            best = pos;
            distance = squaredDistance;
            priority = rank;
        }
    }
}
