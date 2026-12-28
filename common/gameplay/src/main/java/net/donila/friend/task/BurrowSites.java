package net.donila.friend.task;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashSet;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Zones;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.BurrowPlan.Kind;

/** Score only shelters that can be sealed without disturbing the player's house. */
abstract class BurrowSites<W, P, D, M> {
    abstract Iterable<D> horizontal();
    abstract D[] sides();
    abstract D north();
    abstract D opposite(D d);
    abstract D clockwise(D d);
    abstract P next(P p, D d);
    abstract P offset(P p, int x, int y, int z);
    abstract P feet(BoryaEntity who);
    abstract double distance(P p, P q);
    abstract double distance(P p, BoryaEntity who);
    abstract double x(P p);
    abstract double z(P p);
    abstract Burrow create(Kind kind, P stand, List<P> dig, P bed, D along, List<P> close, List<P> open);
    abstract List<P> inside(W world, Zones.Zone zone, BoryaEntity who);
    abstract boolean door(W world, P p);
    abstract P frozen(P p);
    abstract boolean supports(W world, P p);
    abstract int y(P p);
    abstract boolean intersects(BoryaEntity who, P p);
    abstract void align(BoryaEntity who, P feet);
    abstract String label(P p);

    final List<P> home(BoryaEntity who, W world, double radius) {
        HomeMemory.Home home = who.home().home();
        if (home == null || home.cornerX().length < 3 || Math.hypot(who.getX() - home.x(), who.getZ() - home.z()) > radius) {
            return Collections.emptyList();
        }
        double[] x = new double[home.cornerX().length];
        double[] z = new double[home.cornerZ().length];
        for (int i = 0; i < x.length; i++) {
            x[i] = home.cornerX()[i];
            z[i] = home.cornerZ()[i];
        }
        return inside(world, new Zones.Zone(x, z, home.lower(), home.top(), 0), who);
    }

    final Set<P> placeHome(BoryaEntity who, W world, double radius) {
        Set<P> places = new LinkedHashSet<>();
        for (P p : home(who, world, radius)) {
            if (!door(world, p) && !door(world, offset(p, 0, 1, 0))) places.add(frozen(p));
        }
        return places;
    }

    final boolean clearForBlock(BoryaEntity who, P p) {
        if (!intersects(who, p)) return true;
        align(who, feet(who));
        return !intersects(who, p);
    }

    static boolean reached(double dx, double dy, double dz) {
        return dx * dx + dz * dz <= 0.2025 && Math.abs(dy) < 1.0;
    }

    final boolean at(BoryaEntity who, P p) {
        return reached(who.getX() - x(p), who.getY() - y(p), who.getZ() - z(p));
    }

    final boolean stands(W world, P p) {
        return empty(world, p) && empty(world, offset(p, 0, 1, 0)) && supports(world, offset(p, 0, -1, 0));
    }
    abstract boolean empty(W world, P p);
    abstract boolean free(W world, BoryaEntity who, List<P> positions);
    abstract boolean hard(W world, List<P> positions);
    abstract boolean dry(W world, List<P> positions);
    abstract double cost(BoryaEntity who, W world, List<P> dig);
    abstract int drops(BoryaEntity who, W world, List<P> dig);
    abstract boolean walk(BoryaEntity who, P p);
    abstract boolean air(W world, P p);
    abstract void lay(BoryaEntity who, P p, D d);
    abstract boolean dig(BoryaEntity who, W world, P p, Object owner);
    abstract void remember(BoryaEntity who, List<P> open, List<P> close);
    abstract M angry(W world, P p);
    abstract void push(BoryaEntity who, M mob);
    abstract long time(W world);
    abstract void center(BoryaEntity who, P p);
    abstract boolean place(BoryaEntity who, W world, P p);
    abstract boolean hurt(BoryaEntity who);

    P middle(Set<P> positions) {
        if (positions.isEmpty()) return null;
        double x = 0, z = 0;
        for (P p : positions) {
            x += x(p);
            z += z(p);
        }
        x /= positions.size();
        z /= positions.size();
        P best = null;
        double nearest = Double.MAX_VALUE;
        for (P p : positions) {
            double far = Math.pow(x(p) - x, 2) + Math.pow(z(p) - z, 2);
            if (far < nearest) {
                nearest = far;
                best = p;
            }
        }
        return best;
    }

    Burrow find(BoryaEntity who, W world, boolean allowHome) {
        if (allowHome) {
            List<P> inside = home(who, world, 32);
            P best = null;
            double nearest = Burrow.HOME_NEAREST * Burrow.HOME_NEAREST;
            for (P p : inside) {
                double far = distance(p, who);
                if (far < nearest) {
                    nearest = far;
                    best = p;
                }
            }
            if (best != null) {
                D along = north();
                for (D d : horizontal()) {
                    if (inside.contains(next(best, d))) {
                        along = d;
                        break;
                    }
                }
                List<P> none = Collections.emptyList();
                return create(Kind.HOME, best, none, best, along, none, none);
            }
        }
        Burrow shelter = search(who, world, true);
        if (shelter == null) shelter = search(who, world, false);
        if (shelter != null && shelter.digHome(Burrow.placeHome(who, MinePort.server(who), 48))) return null;
        return shelter;
    }

    private P up(P p) { return offset(p, 0, 1, 0); }
    private P down(P p) { return offset(p, 0, -1, 0); }

    private Burrow search(BoryaEntity who, W world, boolean wall) {
        P origin = feet(who);
        int radius = wall ? Burrow.WALL_NEAREST : Burrow.DOWN_NEAREST;
        int blocks = Burrow.block(who);
        Burrow best = null;
        double cheapest = Double.MAX_VALUE;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    P first = offset(origin, dx, dy, dz);
                    if (!stands(world, first)) continue;
                    for (D direction : horizontal()) {
                        D side = clockwise(direction);
                        D along = wall ? side : direction;
                        P second = next(first, along);
                        if (wall ? !stands(world, second) : (!empty(world, second) || !empty(world, up(second)))) continue;
                        List<P> entrance = wall ? Arrays.asList(first, second, up(first), up(second)) : Arrays.asList(first, second);
                        if (!free(world, who, entrance)) continue;
                        P a = wall ? next(first, direction) : down(first);
                        P b = wall ? next(a, side) : down(second);
                        List<P> dig = wall ? Arrays.asList(up(a), a, up(b), b) : Arrays.asList(a, b);
                        double ticks = cost(who, world, dig);
                        if (ticks < 0) continue;
                        List<P> shell = wall
                            ? Arrays.asList(next(a, direction), next(up(a), direction), next(b, direction), next(up(b), direction),
                                next(a, opposite(side)), next(up(a), opposite(side)), next(b, side), next(up(b), side),
                                up(up(a)), up(up(b)), down(a), down(b))
                            : Arrays.asList(next(a, opposite(direction)), next(b, direction), next(a, side), next(a, opposite(side)),
                                next(b, side), next(b, opposite(side)), down(a), down(b));
                        if (!hard(world, shell) || !dry(world, dig) || blocks + drops(who, world, dig) < entrance.size()) continue;
                        double price = ticks + Math.sqrt(distance(first, origin)) * 5;
                        if (price < cheapest) {
                            cheapest = price;
                            best = create(wall ? Kind.WALL : Kind.DOWN, first, dig, a, along, entrance,
                                wall ? Arrays.asList(up(first), first) : entrance);
                        }
                    }
                }
            }
        }
        return best;
    }
}
