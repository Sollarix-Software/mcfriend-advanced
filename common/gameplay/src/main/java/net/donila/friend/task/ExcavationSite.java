package net.donila.friend.task;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.BoryaBed;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.home.Placed;
import static net.donila.friend.task.BlockReserve.offFromEdgeHome;

/** Find a reachable place to gather building blocks without cutting through
 * the player's home, supports, fluids or structures. */
abstract class ExcavationSite<W,P,U,F> {
    abstract P point(int x, int y, int z);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract String label(P p);
    abstract double px(U u);
    abstract double py(U u);
    abstract double pz(U u);
    abstract P below(P p, int amount);
    abstract P above(P p);
    abstract P offset(P p, int dx, int dy, int dz);
    abstract long time(W w);
    abstract int surface(W w, int x, int z);
    abstract int sky(W w, int x, int z);
    abstract boolean loaded(W w, P p);
    abstract boolean accessible(W w, P p);
    abstract boolean snow(W w, P p);
    abstract boolean ground(W w, P p);
    abstract boolean clear(W w, P p);
    abstract boolean inside(HomeMemory.Home home, P p);
    abstract boolean lava(W w, P p);
    abstract boolean natural(W w, P p);
    abstract boolean empty(W w, P p);
    abstract boolean dry(W w, P p);
    abstract Placed placed(W w);
    abstract boolean nearby(Placed placed, P p, int distance);
    abstract boolean built(Placed placed, P p);
    abstract F door(W w, P p);
    abstract F opposite(F f);
    abstract Iterable<F> horizontal();
    abstract P next(P p, F f);
    abstract double distance(BoryaEntity who, P p);
    abstract BlockStock.Pit pit(P center, int bound, int layer, int[] top, int radius);
    abstract U player(W w, BoryaEntity who, double range);
    abstract boolean ordinary(U player);
    abstract boolean sees(BoryaEntity who, U player);
    abstract boolean ask(BoryaEntity who, U player);

    boolean requestBlocks(W world, BoryaEntity who) {
        U you = player(world, who, 8.0);
        return ordinary(you) && sees(who, you) && ask(who, you);
    }

    boolean day(W world3) {
        long t = time(world3) % 24000L;
        return t < 11000L || t >= 23460L;
    }

    boolean sunset(W world3) {
        long t = time(world3) % 24000L;
        return t >= 11500L && t < 23460L;
    }

    P foundPlace(BlockReserve<W> order, List<P> rejected, W world3, BoryaEntity who, HomeMemory.Home home, P fromWhere) {
        order.unclear = false;
        if (home == null && fromWhere == null) {
            order.unclear = true;
            return null;
        }
        P startN = null;
        if (home != null && (BoryaBed.inHome(home, ErrandWorld.block(who)) || offFromEdgeHome(home, who.getX(), who.getZ()) <= 0.0)) {
            startN = behindDoor(world3, who, home);
            if (startN == null) {
                order.unclear = true;
                return null;
            }
        }

        double x0;
        double x1;
        double z0;
        double z1;
        if (fromWhere != null) {
            x0 = x1 = x(fromWhere);
            z0 = z1 = z(fromWhere);
        } else {
            float[] xs = home.cornerX();
            float[] zs = home.cornerZ();
            x0 = home.x() - 8.0;
            x1 = home.x() + 8.0;
            z0 = home.z() - 8.0;
            z1 = home.z() + 8.0;

            for (int i = 0; i < xs.length; i++) {
                x0 = Math.min(x0, xs[i]);
                x1 = Math.max(x1, xs[i]);
                z0 = Math.min(z0, zs[i]);
                z1 = Math.max(z1, zs[i]);
            }
        }

        int ox0 = (int)Math.floor(x0 - 64.0 - 8.0);
        int ox1 = (int)Math.ceil(x1 + 64.0 + 8.0);
        int oz0 = (int)Math.floor(z0 - 64.0 - 8.0);
        int oz1 = (int)Math.ceil(z1 + 64.0 + 8.0);
        LongOpenHashSet willReach = fromWhere != null ? null : goAround(world3, who, home, ox0, ox1, oz0, oz1, startN);
        if (willReach != null && willReach.size() < 100) {
            order.unclear = true;
            return null;
        }

        List<double[]> candidate = new ArrayList<>();

        for (int x = (int)Math.floor(x0 - 64.0); x <= (int)Math.ceil(x1 + 64.0); x += 4) {
            for (int z = (int)Math.floor(z0 - 64.0); z <= (int)Math.ceil(z1 + 64.0); z += 4) {
                double d3 = fromWhere != null ? Math.hypot(x - x(fromWhere), z - z(fromWhere)) : offFromEdgeHome(home, x + 0.5, z + 0.5);
                boolean byHome = home != null && (fromWhere == null ? d3 : offFromEdgeHome(home, x + 0.5, z + 0.5)) <= 35.0;
                if (!byHome && !(d3 > 64.0) && (willReach == null || willReach.contains(pillar2(x, z)))) {
                    boolean bad = false;

                    for (P p : rejected) {
                        if (Math.abs(x(p) - x) <= 8 && Math.abs(z(p) - z) <= 8) {
                            bad = true;
                            break;
                        }
                    }

                    if (!bad) {
                        candidate.add(new double[]{x, z, d3});
                    }
                }
            }
        }

        candidate.sort((a, b) -> Double.compare(a[2], b[2]));
        Placed setDown = placed(world3);
        P best = null;
        double firstD = 0.0;
        int bestSlope = -1;
        int checked = 0;

        for (double[] toward : candidate) {
            if (best != null && toward[2] > firstD + 8.0 || ++checked > 120) {
                break;
            }

            int x = (int)toward[0];
            int z = (int)toward[1];
            P top = point(x, topPillar(world3, x, z), z);
            if (ground(world3, top)) {
                int fit = 0;
                int lower = Integer.MAX_VALUE;
                int height = Integer.MIN_VALUE;

                for (int dx = -2; dx <= 2; dx++) {
                    for (int dz = -2; dz <= 2; dz++) {
                        P cell = point(x + dx, topPillar(world3, x + dx, z + dz), z + dz);
                        if (mayDig(world3, cell, home, null)) {
                            fit++;
                            lower = Math.min(lower, y(cell));
                            height = Math.max(height, y(cell));
                        }
                    }
                }

                if (fit >= 15 && !nearby(setDown, top, 8)) {
                    int SLOPE = height - lower;
                    if (best == null) {
                        firstD = toward[2];
                    }

                    if (best == null || SLOPE > bestSlope) {
                        best = top;
                        bestSlope = SLOPE;
                    }
                }
            }
        }

        return best;
    }

    P behindDoor(W world3, BoryaEntity who, HomeMemory.Home home) {
        float[] xs = home.cornerX();
        float[] zs = home.cornerZ();
        if (xs.length < 3) {
            return null;
        }

        int x0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int z0 = Integer.MAX_VALUE;
        int z1 = Integer.MIN_VALUE;

        for (int i = 0; i < xs.length; i++) {
            x0 = Math.min(x0, (int)Math.floor(xs[i]));
            x1 = Math.max(x1, (int)Math.ceil(xs[i]));
            z0 = Math.min(z0, (int)Math.floor(zs[i]));
            z1 = Math.max(z1, (int)Math.ceil(zs[i]));
        }

        P door = null;
        P OPENING = null;
        double doorNearest = Double.MAX_VALUE;
        double openingNearest = Double.MAX_VALUE;

        for (int y = home.lower() - 1; y <= home.lower() + 2; y++) {
            for (int x = x0 - 1; x <= x1 + 1; x++) {
                for (int z = z0 - 1; z <= z1 + 1; z++) {
                    P p = point(x, y, z);
                    F facing = door(world3, p);
                    if (facing != null) {
                        for (int side = 0; side < 2; side++) {
                            P by = next(p, side == 0 ? facing : opposite(facing));
                            P feet = outsideGettingUp(world3, home, by);
                            double d3 = feet == null ? Double.MAX_VALUE : distance(who, feet);
                            if (d3 < doorNearest) {
                                doorNearest = d3;
                                door = feet;
                            }
                        }
                    } else if (door == null && inside(home, p) && gettingUp(world3, p)) {
                        for (F toward : horizontal()) {
                            P feet = outsideGettingUp(world3, home, next(p, toward));
                            double d3 = feet == null ? Double.MAX_VALUE : distance(who, feet);
                            if (d3 < openingNearest) {
                                openingNearest = d3;
                                OPENING = feet;
                            }
                        }
                    }
                }
            }
        }

        P where = door != null ? door : OPENING;
        if (where != null) {
            McFriend.LOGGER.info("Боря: блоки — я в доме, место ищу от {} {}", door != null ? "двери" : "проёма", label(where));
        }

        return where;
    }

    private P outsideGettingUp(W world3, HomeMemory.Home home, P by) {
        if (!inside(home, by) && !(offFromEdgeHome(home, x(by) + 0.5, z(by) + 0.5) <= 0.0)) {
            for (int down = 0; down <= 2; down++) {
                P feet = below(by, down);
                if (gettingUp(world3, feet)) {
                    return feet;
                }

                if (!empty(world3, feet)) {
                    return null;
                }
            }

            return null;
        } else {
            return null;
        }
    }

    private boolean gettingUp(W world3, P feet) {
        return empty(world3, feet)
            && dry(world3, feet)
            && empty(world3, above(feet))
            && !empty(world3, below(feet, 1));
    }

    private long pillar2(int x, int z) {
        return (long)x << 32 | z & 4294967295L;
    }

    private LongOpenHashSet goAround(W world3, BoryaEntity who, HomeMemory.Home home, int x0, int x1, int z0, int z1, P startN) {
        LongOpenHashSet wasThere = new LongOpenHashSet();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        int sx = startN != null ? x(startN) : ErrandWorld.block(who).getX();
        int sz = startN != null ? z(startN) : ErrandWorld.block(who).getZ();
        int sy = startN != null ? y(startN) - 1 : (int)Math.floor(who.getY() + 0.01) - 1;
        wasThere.add(pillar2(sx, sz));
        queue.add(new int[]{sx, sz, sy});
        if (surface(world3, sx, sz) - 1 > sy + 1) {
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    int x = sx + dx;
                    int z = sz + dz;
                    if (x >= x0 && x <= x1 && z >= z0 && z <= z1 && loaded(world3, point(x, 0, z))) {
                        int y = surface(world3, x, z) - 1;
                        if (Math.abs(y - sy) <= 1 && wasThere.add(pillar2(x, z))) {
                            queue.add(new int[]{x, z, y});
                        }
                    }
                }
            }
        }

        int[][] sides = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        Placed setDown = placed(world3);

        while (!queue.isEmpty() && wasThere.size() < BlockStock.GO_AROUND) {
            int[] toward = queue.poll();

            for (int[] with : sides) {
                int nx = toward[0] + with[0];
                int nz = toward[1] + with[1];
                if (nx >= x0 && nx <= x1 && nz >= z0 && nz <= z1 && !wasThere.contains(pillar2(nx, nz)) && loaded(world3, point(nx, 0, nz))) {
                    int ny = surface(world3, nx, nz) - 1;
                    P top = point(nx, ny, nz);
                    if (!lava(world3, top)
                        && (home == null || !inside(home, point(nx, home.lower(), nz)))
                        && (ny - toward[2] <= 1 && toward[2] - ny <= 3 || natural(world3, top) && !built(setDown, top))) {
                        wasThere.add(pillar2(nx, nz));
                        queue.add(new int[]{nx, nz, ny});
                    }
                }
            }
        }

        return wasThere;
    }

    BlockStock.Pit tookOff(W world3, P center, int bound, int layer, int radius) {
        int n = 2 * bound + 1;
        int[] top = new int[n * n];

        for (int dx = -bound; dx <= bound; dx++) {
            for (int dz = -bound; dz <= bound; dz++) {
                int x = x(center) + dx;
                int z = z(center) + dz;
                top[(dx + bound) * n + dz + bound] = loaded(world3, point(x, 0, z)) ? topPillar(world3, x, z) : Integer.MIN_VALUE;
            }
        }

        return pit(center, bound, layer, top, radius);
    }

    BlockStock.Pit nearby(W world3, P where) {
        return byFeet(world3, where, 5, 1, 5);
    }

    BlockStock.Pit byFeet(W world3, P where, int bound, int layer, int radius) {
        BlockStock.Pit ya = tookOff(world3, where, bound, layer, radius);

        for (int i = 0; i < ya.top.length; i++) {
            if (ya.top[i] != Integer.MIN_VALUE && Math.abs(ya.top[i] - (y(where) - 1)) > 2) {
                ya.top[i] = Integer.MIN_VALUE;
            }
        }

        return ya;
    }

    int topPillar(W world3, int x, int z) {
        int y = surface(world3, x, z) - 1;
        if (snow(world3, point(x, y, z))) {
            y--;
        }

        return y;
    }

    boolean mayDig(W world3, P toward, HomeMemory.Home home, U you) {
        if (!accessible(world3, toward) || !ground(world3, toward) || !clear(world3, above(toward))) return false;
        int sky = sky(world3, x(toward), z(toward));

        for (int y = y(toward) + 2; y < sky && y < y(toward) + 24; y++) {
            if (!clear(world3, point(x(toward), y, z(toward)))) {
                return false;
            }
        }

        P under = below(toward, 1);
        if (empty(world3, under)) {
            return false;
        }

        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (!dry(world3, offset(toward, dx, dy, dz))) {
                        return false;
                    }
                }
            }
        }

        Placed setDown = placed(world3);
        if (nearby(setDown, toward, 1)) return false;
        if (home != null && (inside(home, toward)
                || offFromEdgeHome(home, x(toward) + 0.5, z(toward) + 0.5) <= 32.0)) return false;
        return you == null || Math.abs(x(toward) + 0.5 - px(you)) >= 1.3
            || Math.abs(z(toward) + 0.5 - pz(you)) >= 1.3
            || y(toward) >= py(you) || y(toward) < py(you) - 3.0;
    }
}
