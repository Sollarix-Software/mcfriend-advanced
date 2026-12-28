package net.donila.friend.task;
import java.util.UUID;
import net.donila.friend.wood.Request;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.wood.Trees;

/** Stand, landing and storage searches. The caller supplies block access and biome tags. */
abstract class ForestTerrain<W, P, Direction, C, S, U> {
    abstract boolean built(W world, P p);
    abstract boolean foliage(S state);
    abstract boolean replaceable(S state);
    abstract boolean smallPlant(S state);
    abstract boolean snow(S state);
    abstract U findPlayer(W world, UUID id);
    abstract boolean living(U player);
    abstract double range(U player, BoryaEntity who);

    final boolean soft(W world, P p, S state) {
        return !built(world, p) && (foliage(state) || replaceable(state) || smallPlant(state) || snow(state));
    }

    final U player(W world, Request order) {
        U player = order.whose == null ? null : findPlayer(world, order.whose);
        return player != null && living(player) ? player : null;
    }

    final U recipient(BoryaEntity who, W world, Request order) {
        return who.mine().youUnreachable() ? null : player(world, order);
    }

    final double recipientDistance(BoryaEntity who, W world, Request order) {
        U player = recipient(who, world, order);
        return player == null ? Double.POSITIVE_INFINITY : range(player, who);
    }

    abstract P position(int x, int y, int z);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract long pack(P p);
    abstract P copy(P p);
    abstract P off(P p, int dx, int dy, int dz);
    abstract Iterable<Direction> horizontal();
    abstract P side(P p, Direction d);
    abstract P foot(BoryaEntity who);
    abstract double height(BoryaEntity who);
    abstract double distance(BoryaEntity who, P p);
    abstract double centerDistance(BoryaEntity who, P p);
    abstract int minimum(W world);
    abstract boolean clear(W world, P p);
    abstract boolean passable(W world, P p);
    abstract boolean sturdy(W world, P p);
    abstract P lower(Trees.Tree tree);
    abstract boolean dynamic(Trees.Tree tree);
    abstract boolean canApproach(BoryaEntity who, W world, Trees.Tree tree, P p);
    abstract Object block(W world, P p);
    abstract boolean forest(W world, P p);
    abstract Iterable<P> box(int x0, int y0, int z0, int x1, int y1, int z1);
    abstract boolean protectedFromRain(W world, P p);
    abstract boolean loaded(W world, P p);
    abstract boolean storage(W world, P p);
    abstract boolean chest(W world, P p);
    abstract boolean left(W world, P p);
    abstract boolean trapped(W world, P p);
    abstract boolean inside(HomeMemory.Home home, P p);
    abstract C at(W world, HomeMemory.Home home, P p);
    abstract boolean space(C chest, BoryaEntity who);
    abstract int seeds(C chest);
    abstract boolean seedSpace(C chest);

    private P up(P p, int amount) { return off(p, 0, amount, 0); }
    private P atY(P p, int level) { return position(x(p), level, z(p)); }

    static double standCost(double trunkDistance, double walkSquared) {
        return trunkDistance * 100.0 + Math.sqrt(walkSquared);
    }

    P forestAlongMap(W world3, P fromWhere) {
        P best2 = null;
        double nearest = Double.MAX_VALUE;

        for (int dx = -256; dx <= 256; dx += 16) {
            for (int dz = -256; dz <= 256; dz += 16) {
                double d = Math.hypot(dx, dz);
                if (!(d > 256.0) && !(d < 32.0) && !(d >= nearest)) {
                    P where = position(x(fromWhere) + dx, y(fromWhere), z(fromWhere) + dz);
                    if (forest(world3, where)) {
                        best2 = where;
                        nearest = d;
                    }
                }
            }
        }

        return best2;
    }

    P whereStands(W world3, Trees.Tree d3, BoryaEntity who, LongOpenHashSet bad) {
        P lower = lower(d3);
        boolean dynamic = dynamic(d3);

        while (!dynamic && y(lower) > minimum(world3) && clear(world3, up(lower, -1))) {
            lower = up(lower, -1);
        }

        List<P> trunk = new ArrayList<>();
        trunk.add(lower);
        if (d3.giant()) {
            trunk.add(off(lower, 1, 0, 0));
            trunk.add(off(lower, 0, 0, 1));
            trunk.add(off(lower, 1, 0, 1));
        }

        int growth = (int)Math.ceil(height(who));
        P best = null;
        double better = Double.MAX_VALUE;

        int range = dynamic ? 4 : 3;
        for (P b : trunk) {
            for (int dx = -range; dx <= range; dx++) {
                for (int dz = -range; dz <= range; dz++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        P feet = off(b, dx, dy, dz);
                        if (!trunk.contains(atY(feet, y(b))) && !bad.contains(pack(feet)) && mayStands(world3, feet, growth)) {
                            double toTrunk = Double.MAX_VALUE;

                            for (P with : trunk) {
                                toTrunk = Math.min(toTrunk, Math.hypot(x(feet) - x(with), z(feet) - z(with)));
                            }

                            double rate = standCost(toTrunk, distance(who, feet));
                            if (rate < better
                                && (!dynamic || canApproach(who, world3, d3, feet))) {
                                best = feet;
                                better = rate;
                            }
                        }
                    }
                }
            }
        }

        if (best != null && better >= 150.0) {
            McFriend.LOGGER
                .info(
                    "Боря: дрова — встать вплотную нельзя ({}), встану в {} от ствола",
                    whySoNotClose(world3, trunk, growth),
                    String.format("%.1f", Math.floor(better / 100.0 * 10.0) / 10.0)
                );
        }

        return best;
    }

    String whySoNotClose(W world3, List<P> trunk, int growth) {
        P b = trunk.get(0);

        for (Direction toward : horizontal()) {
            P feet = side(b, toward);
            if (!trunk.contains(feet)) {
                return toward
                    + ": под ногами "
                    + block(world3, up(feet, -1))
                    + ", в ногах "
                    + block(world3, feet)
                    + ", выше "
                    + block(world3, up(feet, 1))
                    + ", рост "
                    + growth;
            }
        }

        return "?";
    }

    boolean mayStands(W world3, P feet, int growth) {
        if (!sturdy(world3, up(feet, -1))) return false;
        for (int i = 0; i < growth; i++) {
            if (!passable(world3, up(feet, i))) return false;
        }
        return true;
    }

    final P nearbyFromBelow(W world3, P lower, BoryaEntity who) {
        int growth = (int)Math.ceil(height(who));
        P best = null;
        double nearest = Double.MAX_VALUE;

        for (Direction toward : horizontal()) {
            for (int dy = -1; dy <= 1; dy++) {
                P feet = up(side(lower, toward), dy);
                if (mayStands(world3, feet, growth)) {
                    double d = distance(who, feet);
                    if (d < nearest) {
                        best = copy(feet);
                        nearest = d;
                    }
                }
            }
        }

        return best;
    }

    P placeForPillar(W world3, BoryaEntity who, int top, double playerX, double playerZ) {
        P b = foot(who);
        P best = null;
        double cheaper = Double.MAX_VALUE;

        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                for (int dy = 2; dy >= -2; dy--) {
                    P lower = off(b, dx, dy, dz);
                    if (gettingUp(world3, lower)) {
                        int height = top - y(lower);
                        if (height >= 1 && height <= 16 && empty(world3, lower, top + 1) && existsRoof(world3, atY(lower, top))) {
                            double price = height * 2.0 + Math.hypot(dx, dz) + 0.5 * Math.hypot(playerX - x(lower) - 0.5, playerZ - z(lower) - 0.5);
                            if (price < cheaper) {
                                cheaper = price;
                                best = copy(lower);
                            }
                        }
                        break;
                    }
                }
            }
        }

        return best;
    }

    private boolean gettingUp(W world3, P feet) {
        P under = up(feet, -1);
        return sturdy(world3, under) && passable(world3, feet) && passable(world3, up(feet, 1));
    }

    private boolean empty(W world3, P lower, int toY) {
        for (int y = y(lower); y <= toY; y++) {
            if (!passable(world3, atY(lower, y))) {
                return false;
            }
        }

        return true;
    }

    private boolean existsRoof(W world3, P top) {
        for (Direction toward : horizontal()) {
            if (gettingUp(world3, side(top, toward))) {
                return true;
            }
        }

        return false;
    }

    P chestInHome(W world3, HomeMemory.Home home, BoryaEntity who) {
        P best2 = null;
        double nearest = Double.MAX_VALUE;
        int cx = (int)Math.floor(home.x());
        int cz = (int)Math.floor(home.z());
        int saw = 0;
        int out = 0;

        for (P p : box(cx - 24, home.lower() - 1, cz - 24, cx + 24, home.top() + 1, cz + 24)) {
            if (storage(world3, p) && !trapped(world3, p)) {
                saw++;
                if (!inside(home, p)) {
                    out++;
                } else {
                    C boxN = at(world3, who.home().home(), p);
                    if (boxN != null && space(boxN, who)) {
                        double d = distance(who, p);
                        if (d < nearest) {
                            best2 = copy(p);
                            nearest = d;
                        }
                    }
                }
            }
        }

        if (best2 == null) {
            McFriend.LOGGER
                .info(
                    "Боря: дрова — сундуков у дома {}, вне дома {}; дом {}–{} по высоте, середина {}, {}",
                    new Object[]{saw, out, home.lower(), home.top(), String.format("%.1f", home.x()), String.format("%.1f", home.z())}
                );
        }

        return best2;
    }

    P whereDry(W world3, BoryaEntity who) {
        P best2 = null;
        double nearest = Double.MAX_VALUE;
        int growth = (int)Math.ceil(height(who));

        P b = foot(who);
        for (P p : box(x(b) - 12, y(b) - 3, z(b) - 12, x(b) + 12, y(b) + 3, z(b) + 12)) {
            if (protectedFromRain(world3, up(p, growth)) && mayStands(world3, p, growth)) {
                double d = distance(who, p);
                if (d < nearest) {
                    best2 = copy(p);
                    nearest = d;
                }
            }
        }

        return best2;
    }

    List<P> chest2(W world3, HomeMemory.Home home) {
        List<P> all = new ArrayList<>();
        int cx = (int)Math.floor(home.x());
        int cz = (int)Math.floor(home.z());

        for (P p : box(cx - 24, home.lower() - 1, cz - 24, cx + 24, home.top() + 1, cz + 24)) {
            if (loaded(world3, p) && chest(world3, p) && !trapped(world3, p)
                    && inside(home, p) && !left(world3, p) && at(world3, home, p) != null) {
                all.add(copy(p));
            }
        }

        return all;
    }

    int inChest(W world3, HomeMemory.Home home) {
        int n = 0;

        for (P p : chest2(world3, home)) {
            n += seeds(at(world3, home, p));
        }

        return n;
    }

    P chestWithPlace(W world3, BoryaEntity who, HomeMemory.Home home) {
        P nearest = null;
        double far = Double.MAX_VALUE;

        for (P p : chest2(world3, home)) {
            double d = centerDistance(who, p);
            if (d < far && seedSpace(at(world3, home, p))) {
                nearest = p;
                far = d;
            }
        }

        return nearest;
    }

    P chestSapling(W world3, HomeMemory.Home home) {
        P better = null;
        int more = 0;

        for (P p : chest2(world3, home)) {
            int n = seeds(at(world3, home, p));
            if (n > more) {
                better = p;
                more = n;
            }
        }

        return better;
    }

}
