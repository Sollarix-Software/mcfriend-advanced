package net.donila.friend.skills;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** Older worlds rank every label against one stack. Modern worlds cache one mark per chest. */
final class ChestLabels<S> {
    private final String itemCategory;
    private final String itemName;
    private final Predicate<S> exact;
    private final Predicate<String> itemLabel;
    private S sample;
    private String frameCategory;
    private String sign;
    private String signCategory;
    private int priority = Integer.MAX_VALUE;
    boolean personal;

    ChestLabels(String category, String name, Predicate<S> exact) {
        this.itemCategory = category;
        this.itemName = name;
        this.exact = exact;
        this.itemLabel = text -> FriendshipRules.exactItemName(text, name);
    }

    ChestLabels(Predicate<String> itemLabel) {
        this.itemCategory = null;
        this.itemName = null;
        this.exact = null;
        this.itemLabel = itemLabel;
    }

    <D> boolean signs(D[] sides, Function<D, String> read) {
        for (D side : sides) {
            String text = read.apply(side);
            if (text == null) {
                personal = true; // The adapter cannot safely inspect this neighbor.
                return false;
            }
            if (text.trim().isEmpty()) continue;
            String category = FriendshipRules.categoryOfSign(text);
            if (category == null && !itemLabel.test(text)) {
                personal = true;
                return false;
            }
            sign = text;
            signCategory = category;
            if (exact != null) consider(FriendshipRules.labelRank(itemCategory, itemName, false, null, text, category));
        }
        return true;
    }

    <F> void frames(Iterable<F> frames, Function<F, S> get, Predicate<S> empty, Function<S, String> id) {
        for (F frame : frames) {
            S item = get.apply(frame);
            if (empty.test(item)) continue;
            sample = item;
            frameCategory = FriendshipRules.categoryOfItem(id.apply(item));
            if (exact != null) consider(FriendshipRules.labelRank(itemCategory, itemName, exact.test(item), frameCategory, null, null));
        }
    }

    private void consider(int rank) { if (rank >= 0) priority = Math.min(rank, priority); }
    int result() { return personal || priority == Integer.MAX_VALUE ? -1 : priority; }

    int rank(String category, String name, S stack, BiPredicate<S, S> same) {
        return personal ? -1 : FriendshipRules.labelRank(category, name, sample != null && same.test(sample, stack),
            frameCategory, sign, signCategory);
    }

    static <T> T best(Iterable<T> candidates, ToIntFunction<T> rank, Predicate<T> available) {
        T best = null;
        int priority = Integer.MAX_VALUE;
        for (T candidate : candidates) {
            int value = rank.applyAsInt(candidate);
            if (value < 0 || value >= priority || !available.test(candidate)) continue;
            best = candidate;
            priority = value;
            if (priority == 0) break;
        }
        return best;
    }
}
