package net.donila.friend.task;

import net.donila.friend.home.HomeMemory;

/** A bed needs two supported spaces, shelter and a safe place to stand. */
abstract class BedSite<W,P,D> {
    abstract Iterable<D> directions();
    abstract P move(P p, D d);
    abstract P feet(P p, D d);
    abstract P at(int x, int y, int z);
    abstract int y(P p);
    abstract double distance(P p, P from);
    abstract boolean inHome(HomeMemory.Home home, P head);
    abstract boolean replaceable(W world, P p);
    abstract boolean supported(W world, P p);
    abstract boolean covered(W world, P p);
    abstract boolean door(W world, P p);
    abstract boolean stand(W world, P p, double height);
    abstract boolean emptyAbove(W world, P p, int dy);
    abstract BedShelter.Place create(P p, D facing, P exit, boolean home, double distance);

    final BedShelter.Place column(W world, int x, int z, double height, HomeMemory.Home home, P origin, int top) {
        int bottom = Math.max(top - 12, y(origin) - 24);
        for (int level = Math.min(top, y(origin) + 24); level >= bottom; level--) {
            P head = at(x, level, z);
            if (distance(head, origin) > 2500) continue;
            BedShelter.Place candidate = place(world, head, height, home, origin);
            if (candidate != null) return candidate;
        }
        return null;
    }

    final BedShelter.Place place(W world, P head, double height, HomeMemory.Home home, P origin) {
        if (!cell(world, head)) return null;
        BedShelter.Place fallback = null;
        for (D facing : directions()) {
            P exit = fit(world, head, facing, height);
            if (exit == null) continue;
            BedShelter.Place candidate = create(head, facing, exit, home != null && inHome(home, head),
                Math.sqrt(distance(head, origin)));
            if (!exit.equals(head)) return candidate;
            if (fallback == null) fallback = candidate;
        }
        return fallback;
    }

    final P fit(W world, P head, D facing, double height) {
        P foot = feet(head, facing);
        if (!cell(world, head) || !cell(world, foot)) return null;
        for (int side = 0; side < 2; side++) {
            for (D direction : directions()) {
                P next = move(side == 0 ? head : foot, direction);
                if (!next.equals(head) && !next.equals(foot) && stand(world, next, height)) return next;
            }
        }
        return emptyAbove(world, head, 1) && emptyAbove(world, head, 2) ? head : null;
    }

    final boolean cell(W world, P p) {
        if (!replaceable(world, p) || !supported(world, p) || !covered(world, p)) return false;
        for (D d : directions()) if (door(world, move(p, d))) return false;
        return true;
    }

    static String label(String head, boolean home, double distance, boolean onBed) {
        return String.format(java.util.Locale.ROOT, "%s%s, %.0f бл от старой, встать %s",
            head, home ? " в доме" : "", distance, onBed ? "на кровать" : "рядом");
    }
}
