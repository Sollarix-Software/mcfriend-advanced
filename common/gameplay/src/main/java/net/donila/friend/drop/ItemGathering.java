package net.donila.friend.drop;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;

/** Inventory insertion can succeed partially. Only credit what actually left the world stack. */
abstract class ItemGathering<D, S> {
    abstract boolean alive(D drop);
    boolean reserved(D drop) { return false; }
    boolean foodGift(Drops.Taken item) { return false; }
    void fed(Drops.Taken item) {}

    static float pitch(float first, float second) { return ((first - second) * 0.7F + 1.0F) * 2.0F; }

    abstract S stack(D drop);
    abstract int count(S stack);
    abstract void pickup(D drop, int amount);
    abstract void discard(D drop);
    abstract void replace(D drop, S rest);
    abstract Drops.Taken received(D drop, S original, int amount);

    final List<Drops.Taken> collect(Iterable<D> drops, UnaryOperator<S> into, Predicate<D> wanted) {
        List<Drops.Taken> result = new ArrayList<>();
        for (D drop : drops) {
            if (!alive(drop) || reserved(drop) || !wanted.test(drop)) continue;
            S original = stack(drop);
            int before = count(original);
            S rest = into.apply(original);
            int taken = before - count(rest);
            if (taken <= 0) continue;
            pickup(drop, taken);
            if (count(rest) == 0) discard(drop);
            else replace(drop, rest);
            Drops.Taken item = received(drop, original, taken);
            if (item.gift() && item.from() != null && foodGift(item)) fed(item);
            result.add(item);
        }
        return result;
    }
}
