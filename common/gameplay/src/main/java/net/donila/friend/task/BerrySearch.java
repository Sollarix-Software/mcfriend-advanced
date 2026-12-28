package net.donila.friend.task;
import java.util.Map;
import net.donila.friend.entity.BoryaEntity;

/** A visible patch, a reachable standing position and the actual drops are distinct targets. */
abstract class BerrySearch<P,D> {
    final BoryaEntity who;
    BerrySearch(BoryaEntity who) { this.who = who; }

    abstract P origin();
    abstract P fixed(P p);
    abstract Iterable<P> area(P center, int width, int below, int above);
    abstract boolean ripe(P p);
    abstract double distance(P p);
    abstract boolean visible(P p);
    abstract P down(P p, int steps);
    abstract boolean solid(P p);
    abstract boolean stand(P p);
    abstract double reach(P p, P vine);
    abstract double walk(P p);
    abstract Iterable<D> drops(P vine, double range);
    abstract double distanceTo(D drop);

    final P find(Map<P, Long> blocked, long now) {
        blocked.values().removeIf(until -> until <= now);
        P best = null;
        double nearest = Double.MAX_VALUE;
        for (P p : area(origin(), Berries.VINE_FAR, 2, 9)) {
            if (!ripe(p) || blocked.containsKey(p)) continue;
            double far = distance(p);
            if (far >= nearest || !visible(p)) continue;
            nearest = far;
            best = fixed(p);
        }
        return best;
    }

    final P approach(P vine) {
        P best = null;
        for (P p : area(vine, 2, 4, 0)) {
            if (!stand(p) || reach(p, vine) > 2.4) continue;
            if (best == null || walk(p) < walk(best)) best = fixed(p);
        }
        return best;
    }

    final P below(P vine) {
        for (int dy = 1; dy <= 12; dy++) {
            P p = down(vine, dy);
            if (stand(p)) return fixed(p);
            if (solid(p)) break;
        }
        return null;
    }

    final D fallen(P vine) {
        D best = null;
        for (D drop : drops(vine, Berries.LIFTS_FAR)) {
            if (best == null || distanceTo(drop) < distanceTo(best)) best = drop;
        }
        return best;
    }
}
