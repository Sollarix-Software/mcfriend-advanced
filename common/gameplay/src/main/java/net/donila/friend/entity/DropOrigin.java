package net.donila.friend.entity;

import java.util.Objects;
import java.util.UUID;
import java.util.function.BiPredicate;

/** A player death marks the item identity, independent of how many items remain. */
public final class DropOrigin<S> {
    private final UUID owner;
    private final S sample;

    public DropOrigin(UUID owner, S sample) {
        this.owner = owner;
        this.sample = sample;
    }

    public UUID owner(S current, BiPredicate<S, S> same) {
        return same.test(sample, current) ? owner : null;
    }

    public static boolean canMerge(UUID first, UUID second) {
        return Objects.equals(first, second);
    }
}
