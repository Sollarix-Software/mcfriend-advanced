package net.donila.friend.perception;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.entity.FriendEntity;

/** A sighting records the first failed visibility test, in game order. */
abstract class OreSight<P, V, B> {
    static final int RADIUS = 6;
    private static final double FIELD_OF_VIEW = 0.5;
    private static final int MIN_LIGHT = 5;

    abstract Iterable<P> area();
    abstract P frozen(P pos);
    abstract B ore(P pos);
    abstract V target(P pos);
    abstract P exposed(P pos);
    abstract double distance(V target);
    abstract double alignment(V target);
    abstract boolean hit(V target, P here);
    abstract int light(P air);
    abstract Eyes.Sighting sighting(P pos, B block, Eyes.Verdict verdict, double distance);

    public static List<Eyes.Sighting> look(FriendEntity friend) {
        List<Eyes.Sighting> seen = new ArrayList<>();
        for (Eyes.Sighting sighting : inspect(friend)) {
            if (sighting.verdict() == Eyes.Verdict.SEEN) seen.add(sighting);
        }
        return seen;
    }

    public static List<Eyes.Sighting> inspect(FriendEntity friend) {
        return new Eyes(friend).scan();
    }

    final List<Eyes.Sighting> scan() {
        List<Eyes.Sighting> result = new ArrayList<>();
        for (P cursor : area()) {
            B block = ore(cursor);
            if (block == null) continue;
            P here = frozen(cursor);
            V target = target(here);
            P air = exposed(here);
            Eyes.Verdict verdict;
            if (air == null) verdict = Eyes.Verdict.BURIED;
            else if (alignment(target) < FIELD_OF_VIEW) verdict = Eyes.Verdict.OUT_OF_VIEW;
            else if (!hit(target, here)) verdict = Eyes.Verdict.BLOCKED;
            else if (light(air) < MIN_LIGHT) verdict = Eyes.Verdict.TOO_DARK;
            else verdict = Eyes.Verdict.SEEN;
            result.add(sighting(here, block, verdict, distance(target)));
        }
        return result;
    }
}
