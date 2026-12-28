package net.donila.friend.box;

import java.util.*;
import java.util.function.BiPredicate;

/** One ledger per dimension. Only explicit owner decisions are persistent. */
public final class StorageLedger<P, W, S, U> {
    private final Map<P, Map<UUID, Boolean>> rules = new HashMap<>();
    private final Map<W, Deque<Source<P, S>>> sources = new WeakHashMap<>();
    private final Map<U, Map.Entry<P, Boolean>> focus = new WeakHashMap<>();

    public interface Writer<P> {
        void write(P pos, UUID owner, boolean allow);
    }

    public void write(Writer<P> writer) {
        rules.forEach((p, owners) -> owners.forEach((id, allow) -> writer.write(p, id, allow)));
    }

    public void put(P pos, UUID owner, boolean allow) {
        rules.computeIfAbsent(pos, ignored -> new HashMap<>()).put(owner, allow);
    }

    public boolean permits(P pos, UUID owner, boolean optIn) {
        Map<UUID, Boolean> owners = rules.get(pos);
        if (owners == null) return !optIn;
        return owner != null && owners.getOrDefault(owner, !optIn);
    }

    public boolean replaced(P pos) {
        sources.values().forEach(entries -> entries.removeIf(entry -> entry.pos.equals(pos)));
        focus.values().removeIf(entry -> entry.getKey().equals(pos));
        return rules.remove(pos) != null;
    }

    public boolean indicate(U player, P pos, boolean allow) {
        Map.Entry<P, Boolean> next = new AbstractMap.SimpleImmutableEntry<>(pos, allow);
        return !next.equals(focus.put(player, next));
    }

    public void clear(U player) { focus.remove(player); }

    private static final class Source<P, S> {
        final P pos;
        final UUID owner;
        final S stack;

        Source(P pos, UUID owner, S stack) {
            this.pos = pos;
            this.owner = owner;
            this.stack = stack;
        }
    }

    public void remember(W who, UUID owner, P pos, S sample, BiPredicate<S, S> same) {
        Deque<Source<P, S>> entries = sources.computeIfAbsent(who, ignored -> new ArrayDeque<>());
        entries.removeIf(e -> same.test(e.stack, sample));
        entries.addFirst(new Source<>(pos, owner, sample));
        if (entries.size() > 36) entries.removeLast();
    }

    public boolean origin(W who, UUID owner, P pos, P second, S stack, BiPredicate<S, S> same) {
        Deque<Source<P, S>> entries = sources.get(who);
        if (entries == null) return false;
        for (Source<P, S> e : entries) {
            if (Objects.equals(e.owner, owner) && (pos.equals(e.pos) || second.equals(e.pos))
                    && same.test(e.stack, stack)) return true;
        }
        return false;
    }
}
