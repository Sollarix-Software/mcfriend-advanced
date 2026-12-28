package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.move.Heat;

/** Assess a vein and search for a place to mine it. An unsafe nearby stance
 * stops the search before considering more distant or buildable positions.
 */
abstract class OreSafety<W,P,U,V,S,F> {
    abstract P freeze(P p);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract String label(P p);
    abstract long pack(P p);
    abstract P below(P p, int dy);
    abstract P above(P p, int dy);
    abstract F[] directions();
    abstract P offset(P p, F d);
    abstract P here(BoryaEntity who);
    abstract V eyes(BoryaEntity who);
    abstract V center(P p);
    abstract V eyeIn(BoryaEntity who, P p);
    abstract V vec(double x, double y, double z);
    abstract V normal(F d);
    abstract boolean vertical(F d);
    abstract boolean alongZ(F d);
    abstract V shift(V origin, V axis, double amount);
    abstract double side(V eye, V point, V normal);
    abstract double distance(P p, V point);
    abstract double squared(P a, P b);
    abstract double box(P p, V eye);
    abstract double ownerDistance(P p, U player);
    abstract Iterable<P> area(P p, int low, int high);
    abstract S state(W w, P p);
    abstract boolean empty(W w, P p);
    abstract boolean solid(W w, P p);
    abstract boolean dry(W w, P p);
    abstract boolean water(W w, P p);
    abstract boolean lava(W w, P p);
    abstract double fluidHeight(W w, P p);
    abstract boolean spillsWithTop(W w, P p);
    abstract boolean sawPoint(W w, BoryaEntity who, V eye, V point);
    abstract boolean supportsPlayer(W w, P p);
    abstract boolean built(W w, P p);
    abstract boolean floor(BoryaEntity who, P p);
    abstract boolean natural(S s);
    abstract float hardness(W w, S s, P p);
    abstract boolean skilled(S s);
    abstract boolean tool(BoryaEntity who, S s);
    abstract Underground.Ore kind(S s);
    abstract Set<P> vein(W w, P p, Underground.Ore ore);
    abstract Set<P> cells(Pickaxe.Vein vein);
    abstract Heat heat(W w);
    abstract int danger(Heat heat, P p);
    abstract int height(BoryaEntity who);
    abstract boolean stand(W w, BoryaEntity who, P p);
    abstract P hit(W w, BoryaEntity who, V eye, V point);

    Pickaxe.Decision inPlaceShow(W world3, BoryaEntity who, U you, P b) {
        S s = state(world3, b);
        return skilled(s) && tool(who, s) && !Tiredness.tired(who) && you != null && !(ownerDistance(b, you) > 24.0)
            ? decisionOreVein(world3, who, b)
            : null;
    }

    Pickaxe.Decision decisionOreVein(W world3, BoryaEntity who, P b) {
        Underground.Ore which = kind(state(world3, b));
        if (which == null) {
            return Pickaxe.Decision.SILENT;
        }

        Set<P> oreVein = vein(world3, b, which);
        Boolean lava = null;

        for (P toward : oreVein) {
            Boolean l = lavaBy(world3, who, toward);
            if (l != null) {
                lava = l || lava != null && lava;
                if (lava) {
                    break;
                }
            }
        }

        if (lava != null) {
            return lava ? Pickaxe.Decision.LAVA_BY : Pickaxe.Decision.LAVA_BEHIND;
        }

        for (P toward : oreVein) {
            if (waterBy(world3, toward)) {
                return Pickaxe.Decision.SILENT;
            }
        }

        return Pickaxe.Decision.WILL_GET;
    }

    Boolean lavaBy(W world3, BoryaEntity who, P ore) {
        Boolean saw = null;
        V eye2 = eyes(who);
        int ray = 0;

        for (P toward : dangerCell(world3, ore)) {
            if (lava(world3, toward)) {
                if (saw == null) {
                    saw = false;
                }

                if (!saw && ray++ < 24) {
                    double top = fluidHeight(world3, toward);
                    saw = sawPoint(world3, who, eye2, vec(x(toward) + 0.5, y(toward) + Math.max(0.05, top - 0.05), z(toward) + 0.5))
                        || sawPoint(world3, who, eye2, center(toward));
                }
            }
        }

        return saw;
    }

    List<P> dangerCell(W world3, P ore) {
        List<P> cell2 = new ArrayList<>();

        for (F d : directions()) {
            cell2.add(offset(ore, d));
        }

        cell2.add(below(ore, 2));
        return cell2;
    }

    boolean lavaUnder(W world3, P ore) {
        return lava(world3, below(ore, 1)) || lava(world3, below(ore, 2));
    }

    boolean oreVeinAboveLava(W world3, P b) {
        Underground.Ore which = kind(state(world3, b));
        if (which == null) {
            return false;
        }

        for (P toward : vein(world3, b, which)) {
            if (lavaUnder(world3, toward)) {
                return true;
            }
        }

        return false;
    }

    boolean waterBy(W world3, P ore) {
        for (F d : directions()) {
            if (water(world3, offset(ore, d))) {
                return true;
            }
        }

        return false;
    }

    boolean opens(W world3, P b) {
        for (F d : directions()) {
            P BEFORE = offset(b, d);
            if (empty(world3, BEFORE) && dry(world3, BEFORE)) {
                return true;
            }
        }

        return false;
    }

    boolean mayUnderSelf(W world3, P ore) {
        P under = below(ore, 1);
        return solid(world3, under) && dry(world3, under) && !lavaUnder(world3, ore);
    }

    boolean willReachFor(W world3, BoryaEntity who, V eye2, P b) {
        return willReachFor(world3, who, eye2, b, 4.5);
    }

    boolean willReachFor(W world3, BoryaEntity who, V eye2, P b, double hand) {
        if (box(b, eye2) > hand * hand) {
            return false;
        }

        for (F d : directions()) {
            P BEFORE = offset(b, d);
            if (empty(world3, BEFORE)) {
                V normal = normal(d);
                V by = vertical(d) ? vec(1.0, 0.0, 0.0) : vec(0.0, 1.0, 0.0);
                V in = alongZ(d) ? vec(1.0, 0.0, 0.0) : vec(0.0, 0.0, 1.0);

                for (double a : MineProspector.POINT_FACES) {
                    for (double bb : MineProspector.POINT_FACES) {
                        V point = shift(shift(shift(center(b), normal, 0.45), by, a), in, bb);
                        if (!(side(eye2, point, normal) <= 0.0)) {
                            P ray = hit(world3, who, eye2, point);
                            if (ray == null || ray.equals(b)) {
                                return true;
                            }
                        }
                    }
                }
            }
        }

        return false;
    }

    P whereGettingUp(W world3, BoryaEntity who, P b) {
        Heat heat = heat(world3);
        boolean[] byLava = new boolean[1];
        P nearest = whereGettingUp(world3, who, b, 2.5, heat, byLava);
        return nearest == null && !byLava[0] ? whereGettingUp(world3, who, b, 4.2, heat, byLava) : nearest;
    }

    boolean placeLava2(W world3, BoryaEntity who, P b) {
        Heat heat = heat(world3);
        boolean[] byLava = new boolean[1];
        if (whereGettingUp(world3, who, b, 2.5, heat, byLava) != null) {
            return false;
        }

        if (byLava[0]) {
            return true;
        }

        if (whereGettingUp(world3, who, b, 4.2, heat, byLava) != null) {
            return false;
        }

        if (byLava[0]) {
            return true;
        }

        boolean[] pointByLava = new boolean[1];
        return whereBuilding(world3, who, b, who.pickaxe().badPlace, heat, pointByLava) == null && pointByLava[0];
    }

    boolean nearest(BoryaEntity who, P place3, P b) {
        return box(b, eyeIn(who, place3)) <= 6.250001;
    }

    private P whereGettingUp(W world3, BoryaEntity who, P b, double far2, Heat heat, boolean[] byLava) {
        boolean spills = spillsWithTop(world3, b);
        Set<Long> bad = who.pickaxe().badPlace;
        P best = null;
        double better = Double.MAX_VALUE;
        double hand = far2 * far2;

        for (P toward : area(b, -6, 1)) {
            if (!toward.equals(b)
                && !below(toward, 1).equals(b)
                && !bad.contains(pack(toward))
                && !lava(world3, below(toward, 1))
                && !lava(world3, below(toward, 2))
                && (!spills || x(toward) != x(b) || z(toward) != z(b) || y(toward) >= y(b))) {
                V eye2 = eyeIn(who, toward);
                if (!(box(b, eye2) > hand)) {
                    double rate = squared(toward, here(who)) + 0.5 * distance(b, eye2);
                    boolean hot = danger(heat, toward) < 3;
                    if ((hot ? !byLava[0] : !(rate >= better)) && stand(world3, who, toward) && willReachFor(world3, who, eye2, b)) {
                        if (hot) {
                            byLava[0] = true;
                        } else {
                            best = freeze(toward);
                            better = rate;
                        }
                    }
                }
            }
        }

        return best;
    }

    P whereBuilding(W world3, BoryaEntity who, P b) {
        return whereBuilding(world3, who, b, who.pickaxe().badPlace);
    }

    private P whereBuilding(W world3, BoryaEntity who, P b, Set<Long> bad) {
        return whereBuilding(world3, who, b, bad, heat(world3), new boolean[1]);
    }

    private P whereBuilding(W world3, BoryaEntity who, P b, Set<Long> bad, Heat heat, boolean[] byLava) {
        if (!who.existsThanBuilding()) {
            return null;
        }

        boolean spills = spillsWithTop(world3, b);
        int growth = height(who);
        double hand = 13.690000000000001;
        List<P> fit = new ArrayList<>();
        List<P> hot = new ArrayList<>();

        for (P toward : area(b, -6, 2)) {
            if (!toward.equals(b)
                && !below(toward, 1).equals(b)
                && !bad.contains(pack(toward))
                && (x(toward) != x(b) || z(toward) != z(b) || y(toward) <= y(b))
                && (!spills || x(toward) != x(b) || z(toward) != z(b) || y(toward) >= y(b))
                && !(box(b, eyeIn(who, toward)) > hand)
                && !lava(world3, below(toward, 1))
                && !lava(world3, below(toward, 2))) {
                boolean empty = true;

                for (int y = 0; y < growth && empty; y++) {
                    P cell = above(toward, y);
                    empty = empty(world3, cell) && dry(world3, cell);
                }

                if (empty && !stand(world3, who, toward)) {
                    (danger(heat, toward) < 3 ? hot : fit).add(freeze(toward));
                }
            }
        }

        P ya = here(who);
        fit.sort(Comparator.comparingDouble(kx -> squared(kx, ya) + 0.5 * distance(b, eyeIn(who, kx))));

        for (P toward : fit) {
            if (willReachFor(world3, who, eyeIn(who, toward), b, 3.7)) {
                return toward;
            }
        }

        for (P toward : hot) {
            if (willReachFor(world3, who, eyeIn(who, toward), b, 3.7)) {
                byLava[0] = true;
                break;
            }
        }

        return null;
    }

    P interference(W world3, BoryaEntity who, P b) {
        V eye2 = eyes(who);
        if (box(b, eye2) > 20.25) {
            return null;
        }

        double[] shift = MineProspector.POINT_FACES;
        P best = null;
        double nearest = Double.MAX_VALUE;

        for (F d : directions()) {
            P BEFORE = offset(b, d);
            if (empty(world3, BEFORE)) {
                V normal = normal(d);
                V by = vertical(d) ? vec(1.0, 0.0, 0.0) : vec(0.0, 1.0, 0.0);
                V in = alongZ(d) ? vec(1.0, 0.0, 0.0) : vec(0.0, 0.0, 1.0);

                for (double a : shift) {
                    for (double bb : shift) {
                        V point = shift(shift(shift(center(b), normal, 0.45), by, a), in, bb);
                        if (!(side(eye2, point, normal) <= 0.0)) {
                            P ray = hit(world3, who, eye2, point);
                            if (ray != null && !ray.equals(b)) {
                                P toward = ray;
                                double far = squared(toward, b);
                                if (far < nearest && fitInterference(world3, who, toward, eye2)) {
                                    nearest = far;
                                    best = freeze(toward);
                                }
                            }
                        }
                    }
                }
            }
        }

        return best;
    }

    P screen(W world3, BoryaEntity who, P b) {
        V eye2 = eyes(who);
        if (box(b, eye2) > 20.25) {
            return null;
        }

        P best2 = null;
        double nearest = Double.MAX_VALUE;

        for (F d : directions()) {
            V normal = normal(d);
            if (!(side(eye2, shift(center(b), normal, 0.5), normal) <= 0.0)) {
                P toward = offset(b, d);
                S s = state(world3, toward);
                if (!empty(world3, toward) && kind(s) == null && !supportsPlayer(world3, toward) && fitInterference(world3, who, toward, eye2)) {
                    P ray = hit(world3, who, eye2, center(toward));
                    if (ray != null && ray.equals(toward)) {
                        double far = distance(toward, eye2);
                        if (far < nearest) {
                            nearest = far;
                            best2 = freeze(toward);
                        }
                    }
                }
            }
        }

        return best2;
    }

    private boolean fitInterference(W world3, BoryaEntity who, P toward, V eye2) {
        S s = state(world3, toward);
        if (natural(s)
            && !(hardness(world3, s, toward) < 0.0F)
            && !(box(toward, eye2) > 20.25)
            && !floor(who, toward)
            && !toward.equals(below(here(who), 1))
            && !built(world3, toward)
            && !spillsWithTop(world3, toward)) {
            for (F d : directions()) {
                if (!dry(world3, offset(toward, d))) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    P whereGettingUpWithoutRay(W world3, BoryaEntity who, P b) {
        Heat heat = heat(world3);
        P best = null;
        double better = Double.MAX_VALUE;
        double hand = 16.0;

        for (P toward : area(b, -5, 1)) {
            if (!toward.equals(b)
                && !below(toward, 1).equals(b)
                && !lava(world3, below(toward, 1))
                && !lava(world3, below(toward, 2))
                && danger(heat, toward) >= 3
                && !(box(b, eyeIn(who, toward)) > hand)) {
                double rate = squared(toward, here(who)) + 0.5 * distance(b, eyeIn(who, toward));
                if (rate < better && stand(world3, who, toward)) {
                    best = freeze(toward);
                    better = rate;
                }
            }
        }

        return best;
    }

    String whySoRemained(W world3, BoryaEntity who, P b) {
        String whySo = whySoRemainedBlock(world3, who, b);
        return floor(who, b) ? "в полу его хода; " + whySo : whySo;
    }

    private String whySoRemainedBlock(W world3, BoryaEntity who, P b) {
        if (lavaBy(world3, who, b) == null && !waterBy(world3, b)) {
            if (who.pickaxe().placeLava.contains(b)) {
                return "у лавы или воды (не берёт по правилу): встать можно только ближе трёх клеток к лаве";
            }

            P alongRule = null;
            double nearest = Double.MAX_VALUE;

            for (P toward : area(b, -6, 2)) {
                if (!toward.equals(b) && !below(toward, 1).equals(b) && stand(world3, who, toward)) {
                    V eye2 = eyeIn(who, toward);
                    double far = box(b, eye2);
                    if (far < nearest && far <= 20.25 && willReachFor(world3, who, eye2, b)) {
                        nearest = far;
                        alongRule = freeze(toward);
                    }
                }
            }

            if (alongRule != null) {
                return String.format(
                    Locale.ROOT, "место есть в %s, оттуда достаёт (%.1f бл): не дошёл или место записано плохим", label(alongRule), Math.sqrt(nearest)
                );
            }

            if (!who.existsThanBuilding()) {
                return "готового места нет, а строить нечем";
            }

            P point = whereBuilding(world3, who, b, java.util.Collections.emptySet());
            return point != null
                ? "точка для стройки есть в "
                    + label(point)
                    + (
                        who.pickaxe().badPlace.contains(pack(point))
                            ? ": записана плохой (ходок к ней не дошёл или оттуда не достал)"
                            : ": к ней не шёл или не дошёл"
                    )
                : "ни готового места, ни точки для стройки (грань в тесной щели или под точкой лава)";
        } else {
            return "у лавы или воды (не берёт по правилу)";
        }
    }

    int[] remainedOpens(W world3, BoryaEntity who, Pickaxe.Vein oreVein) {
        int[] tally = new int[3];

        for (P b : cells(oreVein)) {
            if (kind(state(world3, b)) == oreVein.which) {
                tally[0]++;
                if (opens(world3, b)) {
                    tally[1]++;
                    if (lavaBy(world3, who, b) != null || waterBy(world3, b) || who.pickaxe().placeLava.contains(b)) {
                        tally[2]++;
                    }
                }
            }
        }

        return tally;
    }
}
