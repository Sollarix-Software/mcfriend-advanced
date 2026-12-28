package net.donila.friend.wood;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;

/** The recent cuts are transient when forgotten, the owner's preferred species persist. */
public final class ChopHistory<C, K> {
    static final int REMEMBERS = 5;
    static final long BREAK_TIME = 600L;

    static <P> boolean leafNearby(Iterable<P> box, Predicate<P> alive) {
        for (P point : box) {
            if (alive.test(point)) return true;
        }
        return false;
    }

    static <B, I> Set<B> knownSpecies(List<B> recalled, Iterable<I> items, Function<I, B> log) {
        Set<B> result = new LinkedHashSet<>(recalled);
        for (I item : items) {
            B block = log.apply(item);
            if (block != null) result.add(block);
        }
        return result;
    }

    final Map<UUID, Deque<K>> species = new HashMap<>();
    final Map<UUID, Deque<C>> choppedWood = new HashMap<>();
    final Map<UUID, Long> series = new HashMap<>();
    private final ToLongFunction<C> time;

    public ChopHistory(ToLongFunction<C> time) { this.time = time; }

    public void record(UUID owner, C cut, K kind) {
        Deque<C> recent = choppedWood.computeIfAbsent(owner, key -> new ArrayDeque<>());
        long now = time.applyAsLong(cut);
        if (recent.isEmpty() || now - time.applyAsLong(recent.getFirst()) > BREAK_TIME) series.put(owner, now);
        recent.addFirst(cut);
        while (recent.size() > 40) recent.removeLast();
        Deque<K> kinds = species.computeIfAbsent(owner, key -> new ArrayDeque<>());
        if (!kind.equals(kinds.peekFirst())) {
            kinds.remove(kind);
            kinds.addFirst(kind);
            while (kinds.size() > REMEMBERS) kinds.removeLast();
        }
    }

    public C last(UUID owner) {
        Deque<C> cuts = choppedWood.get(owner);
        return cuts == null ? null : cuts.peekFirst();
    }

    public int count(UUID owner) {
        Deque<C> cuts = choppedWood.get(owner);
        return cuts == null ? 0 : cuts.size();
    }

    public java.util.List<K> kinds(UUID owner) {
        return new java.util.ArrayList<>(species.getOrDefault(owner, new ArrayDeque<>()));
    }

    public long started(UUID owner) { return series.getOrDefault(owner, -1L); }

    public boolean forget(UUID owner) {
        boolean cuts = choppedWood.remove(owner) != null;
        return series.remove(owner) != null || cuts;
    }
}
