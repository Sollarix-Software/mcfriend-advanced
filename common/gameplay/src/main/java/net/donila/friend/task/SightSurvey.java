package net.donila.friend.task;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.donila.friend.task.Sights.Landmark;
import net.donila.friend.task.Sights.Notable;
import net.donila.friend.task.Sights.Thing;

/** A single walk over loaded sections for both idle landmarks and conversation topics. */
abstract class SightSurvey<W, C, S, B> {
    private static final int LIMIT = 256;
    private static final int PER_KIND = 12;
    private static final double COS_HALF_VIEW = Math.cos(Math.toRadians(60.0));

    abstract int minY(W level);
    abstract int maxY(W level);
    abstract C loaded(W level, int cx, int cz);
    abstract S section(C chunk, int sy);
    abstract boolean mayContain(S section, Predicate<B> match);
    abstract B state(S section, int x, int y, int z);
    abstract boolean leaves(B state);
    abstract boolean water(B state);
    abstract int light(B state);
    abstract boolean flower(B state);
    abstract boolean ore(B state);
    abstract boolean curious(B state);
    abstract Notable notable(Landmark kind, int x, int y, int z);
    abstract Thing thing(B state, int x, int y, int z);

    final Landmark landmark(B state) {
        if (leaves(state)) return Landmark.LEAF;
        if (water(state)) return Landmark.WATER;
        if (light(state) >= 10) return Landmark.LIGHT_N;
        if (flower(state)) return Landmark.FLOWER;
        if (ore(state)) return Landmark.ORE;
        return curious(state) ? Landmark.THING : null;
    }

    final List<Notable> landmarks(W level, int x, int y, int z, int radius, int height, IntUnaryOperator random) {
        int[] seen = new int[Landmark.values().length];
        List<List<Notable>> groups = new ArrayList<>();
        for (int i = 0; i < seen.length; i++) groups.add(new ArrayList<>());

        // Reservoirs are independent so abundant leaves cannot crowd out rarer sights.
        scan(level, x, y, z, radius, height, state -> landmark(state) != null, (state, bx, by, bz) -> {
            Landmark kind = landmark(state);
            if (kind == null) return false;
            int index = kind.ordinal();
            int count = ++seen[index];
            List<Notable> group = groups.get(index);
            if (count <= PER_KIND) {
                group.add(notable(kind, bx, by, bz));
            } else {
                int slot = random.applyAsInt(count);
                if (slot < PER_KIND) group.set(slot, notable(kind, bx, by, bz));
            }
            return false;
        });
        List<Notable> result = new ArrayList<>();
        for (List<Notable> group : groups) result.addAll(group);
        return result;
    }

    final void collect(W level, int x, int y, int z, int radius, int height, List<Thing> found) {
        scan(level, x, y, z, radius, height, this::curious, (state, bx, by, bz) -> {
            if (!curious(state)) return false;
            found.add(thing(state, bx, by, bz));
            return found.size() >= LIMIT;
        });
    }

    private interface Visitor<B> {
        boolean done(B state, int x, int y, int z);
    }

    private void scan(W level, int x, int y, int z, int radius, int height, Predicate<B> match, Visitor<B> visit) {
        int minX = x - radius, maxX = x + radius;
        int minZ = z - radius, maxZ = z + radius;
        int minY = Math.max(minY(level), y - height);
        int maxY = Math.min(maxY(level), y + height);
        // Keep chunk and block order stable for seeded choices and truncated results.
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
            int x0 = Math.max(minX, cx << 4), x1 = Math.min(maxX, (cx << 4) + 15);
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                C chunk = loaded(level, cx, cz);
                if (chunk == null) continue;
                int z0 = Math.max(minZ, cz << 4), z1 = Math.min(maxZ, (cz << 4) + 15);
                for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
                    S section = section(chunk, sy);
                    if (section == null || !mayContain(section, match)) continue;
                    int y0 = Math.max(minY, sy << 4), y1 = Math.min(maxY, (sy << 4) + 15);
                    for (int by = y0; by <= y1; by++) {
                        for (int bx = x0; bx <= x1; bx++) {
                            for (int bz = z0; bz <= z1; bz++) {
                                B block = state(section, bx & 15, by & 15, bz & 15);
                                if (visit.done(block, bx, by, bz)) return;
                            }
                        }
                    }
                }
            }
        }
    }

    enum View { ANY, CONE, AHEAD }

    static boolean inCone(double distance, double dot) {
        return distance < 0.01 || dot / distance >= COS_HALF_VIEW;
    }

    static <V> boolean visible(View view, List<V> samples, double yaw, ToDoubleFunction<V> offsetX,
                               ToDoubleFunction<V> offsetZ, Predicate<V> inCone, Predicate<V> clear) {
        double lookX = view == View.AHEAD ? -Math.sin(Math.toRadians(yaw)) : 0;
        double lookZ = view == View.AHEAD ? Math.cos(Math.toRadians(yaw)) : 0;
        for (V point : samples) {
            if (view == View.CONE && !inCone.test(point)) continue;
            if (view == View.AHEAD) {
                double dx = offsetX.applyAsDouble(point), dz = offsetZ.applyAsDouble(point);
                if (dx * dx + dz * dz >= 1.0E-4 && lookX * dx + lookZ * dz < 0.0) continue;
            }
            if (clear.test(point)) return true;
        }
        return false;
    }

    interface Vector<V> {
        V create(double x, double y, double z);
    }

    static <V> List<V> samples(V middle, double cx, double cz, double minX, double minY,
            double minZ, double maxX, double maxY, double maxZ, Vector<V> make) {
        List<V> points = new ArrayList<>(10);
        points.add(middle);
        points.add(make.create(cx, maxY, cz));
        for (double x : new double[]{minX, maxX}) {
            for (double y : new double[]{minY, maxY}) {
                for (double z : new double[]{minZ, maxZ}) points.add(make.create(x, y, z));
            }
        }
        return points;
    }

    static <V> boolean visibleCell(V center, Vector<V> offset, Predicate<V> sees) {
        return sees.test(center) || sees.test(offset.create(0, .45, 0))
            || sees.test(offset.create(.45, .2, 0)) || sees.test(offset.create(-.45, .2, 0))
            || sees.test(offset.create(0, .2, .45)) || sees.test(offset.create(0, .2, -.45));
    }
}
