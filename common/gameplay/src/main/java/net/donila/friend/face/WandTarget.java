package net.donila.friend.face;

import java.util.function.Function;
import java.util.function.Predicate;

/** Remembers a fixed point when the selected entity is no longer available. */
final class WandTarget<E, V> {
    private volatile V point;
    private volatile Object dimension;
    private volatile E entity;

    void select(Object dimension, V point, E entity) {
        this.point = point;
        this.dimension = dimension;
        this.entity = entity;
    }

    V target(Object world, Function<E, V> current) {
        if (!world.equals(dimension)) return null;
        E selected = entity;
        if (selected != null) {
            V eye = current.apply(selected);
            if (eye != null) return eye;
            entity = null;
        }
        return point;
    }

    boolean alive(Predicate<E> valid) {
        E selected = entity;
        return selected != null && valid.test(selected);
    }

    void clear() { select(null, null, null); }
}
