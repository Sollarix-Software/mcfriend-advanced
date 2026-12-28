package net.donila.friend.okno;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

/** Apply equipment and tracked values only when the receiving entity has a matching slot or serializer. */
final class ReplicaUpdates {
    private ReplicaUpdates() {}

    static <S, I> void equipment(List<S> slots, List<I> incoming, Function<S, I> current,
                                 BiPredicate<I, I> same, BiConsumer<S, I> replace) {
        for (int i = 0; i < slots.size() && i < incoming.size(); i++) {
            S slot = slots.get(i);
            I value = incoming.get(i);
            if (!same.test(current.apply(slot), value)) replace.accept(slot, value);
        }
    }

    static <D, T> void tracked(List<D> incoming, ToIntFunction<D> index, IntFunction<T> current,
                               Function<T, Object> localType, Function<D, Object> remoteType,
                               Function<T, Object> localValue, Function<D, Object> remoteValue,
                               BiPredicate<Object, Object> same, Consumer<List<D>> apply) {
        List<D> changes = new ArrayList<>();
        for (D entry : incoming) {
            int id = index.applyAsInt(entry);
            T mine = id < 0 ? null : current.apply(id);
            if (mine != null && localType.apply(mine) == remoteType.apply(entry)
                    && !same.test(localValue.apply(mine), remoteValue.apply(entry))) changes.add(entry);
        }
        if (!changes.isEmpty()) apply.accept(changes);
    }
}
