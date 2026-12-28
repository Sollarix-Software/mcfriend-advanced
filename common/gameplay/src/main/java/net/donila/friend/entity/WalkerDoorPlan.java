package net.donila.friend.entity;

/** Adjacent support directions and the matching open half of a double door. */
abstract class WalkerDoorPlan<L, P, F, S> {
    abstract F[] directions();
    abstract Iterable<F> horizontal();
    abstract F clockwise(F side);
    abstract F counterClockwise(F side);
    abstract P below(P p);
    abstract P next(P p, F side);
    abstract P freeze(P p);
    abstract boolean sameColumn(P a, P b);
    abstract S state(L world, P p);
    abstract boolean door(S state);
    abstract F facing(S s);
    abstract boolean upper(S s);
    abstract boolean openable(S s);
    abstract boolean shut(S s);
    abstract boolean occupied(L world, P p);

    final F towards(P from, P to) {
        for (F side : directions()) if (next(from, side).equals(to)) return side;
        return null;
    }

    final F beside(P from, P to) {
        for (F side : horizontal()) if (sameColumn(next(from, side), to)) return side;
        return null;
    }

    final P second(L world, P door, S state) {
        if (!door(state)) return null;
        F forward = facing(state);
        P lower = upper(state) ? below(door) : door;
        P first = matching(world, next(lower, clockwise(forward)), forward);
        return first != null ? first : matching(world, next(lower, counterClockwise(forward)), forward);
    }

    private P matching(L world, P pos, F forward) {
        S other = state(world, pos);
        if (!openable(other) || shut(other) || facing(other) != forward || upper(other) || occupied(world, pos)) return null;
        return freeze(pos);
    }
}
