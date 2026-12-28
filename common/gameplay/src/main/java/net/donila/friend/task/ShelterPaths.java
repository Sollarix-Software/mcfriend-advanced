package net.donila.friend.task;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Bounded search. Incomplete searches only rule out the origin, not every visited tile. */
abstract class ShelterPaths<P> {
    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DZ = {-1, 0, 1, 0};
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P pos(int x, int y, int z);
    abstract boolean loaded(int x, int z);
    abstract int top(int x, int z);
    abstract boolean stands(P p, double growth);
    abstract boolean emptyFluid(P p);
    abstract boolean dry(P p);
    abstract boolean roof(P p);
    abstract boolean climber(P p);
    abstract boolean passable(P p);

    final P offset(P p, int dx, int dy, int dz) {
        return pos(x(p) + dx, y(p) + dy, z(p) + dz);
    }

    final P pillar(P from, int x, int z, double growth) {
        if (!loaded(x, z)) return null;
        int top = top(x, z);
        int lower = Math.max(top - 12, y(from) - 24);
        for (int y = Math.min(top, y(from) + 24); y >= lower; y--) {
            P where = pos(x, y, z);
            if (emptyFluid(where) && stands(where, growth) && dry(where)) return where;
        }
        return null;
    }

    final P deeper(P cell, double growth) {
        P best = cell;
        int more = dryAround(cell, growth);
        double nearest = 0.0;

        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    P that = offset(cell, dx, dy, dz);
                    if (!that.equals(cell) && emptyFluid(that) && stands(that, growth) && dry(that)) {
                        int dry = dryAround(that, growth);
                        double far = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        if (dry > more || dry == more && far < nearest) {
                            best = that;
                            more = dry;
                            nearest = far;
                        }
                    }
                }
            }
        }

        return best;
    }

    private int dryAround(P cell, double growth) {
        int dry = 0;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                P neighbor = offset(cell, dx, 0, dz);
                if ((dx != 0 || dz != 0) && stands(neighbor, growth) && dry(neighbor)) {
                    dry++;
                }
            }
        }

        return dry;
    }

    final boolean exit(Set<P> withoutExit, P fromWhere, double growth) {
        if (withoutExit.contains(fromWhere)) {
            return false;
        }

        if (!roof(fromWhere)) {
            return true;
        }

        Map<P, Integer> step2 = new HashMap<>();
        ArrayDeque<P> queue = new ArrayDeque<>();
        step2.put(fromWhere, 0);
        queue.add(fromWhere);
        boolean springy2 = false;
        List<P> whereTo = new ArrayList<>(6);

        while (!queue.isEmpty()) {
            P there = queue.poll();
            int sh = step2.get(there);
            if (sh >= 24) {
                springy2 = true;
            } else {
                whereTo.clear();

                for (int side = 0; side < 4; side++) {
                    for (int dy = 1; dy >= -3; dy--) {
                        whereTo.add(offset(there, DX[side], dy, DZ[side]));
                    }
                }
                whereTo.add(offset(there, 0, 1, 0));
                whereTo.add(offset(there, 0, -1, 0));

                for (P that : whereTo) {
                    if (!step2.containsKey(that)) {
                        if (!loaded(x(that), z(that))) {
                            springy2 = true;
                        } else if (step2(there, that, growth)) {
                            if (!roof(that)) {
                                return true;
                            }

                            if (step2.size() >= 1500) {
                                withoutExit.add(fromWhere);
                                return false;
                            }

                            step2.put(that, sh + 1);
                            queue.add(that);
                        }
                    }
                }
            }
        }

        if (springy2) {
            withoutExit.add(fromWhere);
        } else {
            withoutExit.addAll(step2.keySet());
        }

        return false;
    }

    private boolean step2(P there, P that, double growth) {
        if (!stands(that, growth)) {
            return false;
        }

        int cell2 = Math.max(1, (int)Math.ceil(growth));
        int dy = y(that) - y(there);
        if (x(that) == x(there) && z(that) == z(there)) {
            return climber(that) || dy > 0 && climber(there);
        }

        if (dy > 0) {
            for (int k = 1; k <= cell2; k++) {
                if (!passable(offset(there, 0, k, 0))) {
                    return false;
                }
            }

            return true;
        } else {
            for (int y = y(that) + cell2; y <= y(there) + cell2 - 1; y++) {
                if (!passable(pos(x(that), y, z(that)))) {
                    return false;
                }
            }

            return true;
        }
    }

}
