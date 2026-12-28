package net.donila.friend.diary;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** Computations use immutable neighbours. The native view resolves biome and terrain registries. */
abstract class Landscape<P> {
    static final int UNDER_GROUND = 4;
    static final int CAVE = 150;
    static final int GORGE = 8;
    static final int AIR_FAR = 8;
    static final int AIR_NOT_MORE = 2000;
    static final int PIT_HIGHER = 2;
    static final int PIT_FAR = 3;
    static final int PIT_SIDES = 7;
    static final int WATER_FAR = 4;
    static final int OPENS_FAR = 8;
    static final int OPENS_DOWN = 20;
    static final int PUDDLE = 12;
    static final int POND = 250;
    static final int WATER_NOT_MORE = 400;
    static final int MINE_DEEPER = 5;
    static final int MINE_ROOF = 3;
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P pos(int x, int y, int z);
    abstract boolean loaded(P p);
    abstract int land(int x, int z);
    abstract int top(int x, int z);
    abstract int surface(int x, int z);
    abstract boolean wet(P p);
    abstract boolean air(P p);
    abstract boolean solid(int x, int y, int z);
    abstract boolean mine(P p);
    abstract boolean village(P p);
    abstract String biome(P p);
    abstract String edgeAt(P p);
    abstract boolean waterside(P p);
    abstract boolean caveAt(P p);
    abstract boolean ocean(P p, boolean includeShore);
    abstract boolean river(P p);
    abstract Iterable<P> area(P p);
    abstract P stable(P p);

    private static final int[][] SIDES = {{0,-1,0},{0,1,0},{0,0,-1},{0,0,1},{-1,0,0},{1,0,0}};

    final Where.Place describe(P feet) {
        int roof = roof(feet);
        int terrain = land(x(feet), z(feet));
        int lower = terrain - y(feet);
        String nameBiome = biome(feet);
        String inWater = inWater(feet);
        if (mine(feet)) {
            return new Where.Place(inWater.isEmpty() ? "в заброшенной шахте" : inWater + ", в заброшенной шахте", nameBiome, roof, lower, 0, 0, 0);
        }

        if (roof > 0) {
            if (lower < 4) {
                List<String> parts = new ArrayList<>();
                parts.add("под крышей");
                if (!inWater.isEmpty()) {
                    parts.add(inWater);
                }

                withTop(feet, parts, !inWater.isEmpty());
                return new Where.Place(String.join(", ", parts), nameBiome, roof, lower, 0, 0, 0);
            } else {
                int air = flood(
                    feet,
                    2000,
                    cell -> Math.abs(x(cell) - x(feet)) <= 8
                        && Math.abs(y(cell) - y(feet)) <= 8
                        && Math.abs(z(cell) - z(feet)) <= 8
                        && air(cell)
                );
                String underGround = !caveAt(feet) && air < 150 ? "под землёй" : "в пещере";
                return new Where.Place(inWater.isEmpty() ? underGround : inWater + ", " + underGround, nameBiome, roof, lower, air, 0, 0);
            }
        } else {
            List<String> parts = new ArrayList<>();
            if (!inWater.isEmpty()) {
                parts.add(inWater);
                withTop(feet, parts, true);
                return new Where.Place(String.join(", ", parts), nameBiome, roof, lower, 0, 0, 0);
            }

            int pit = pit(feet);
            if (pit >= 7) {
                parts.add("в яме");
            } else if (lower >= 8) {
                parts.add("в ущелье");
            }

            int water2 = withTop(feet, parts, false);
            return new Where.Place(String.join(", ", parts), nameBiome, roof, lower, 0, water2, pit);
        }
    }

    private String inWater(P feet) {
        if (!wet(feet)) return "";
        int volume = flood(feet, WATER_NOT_MORE, this::wet);
        String where = volume < PUDDLE ? "в луже" : volume < POND ? "в пруду"
            : ocean(feet, true) ? "в море" : river(feet) ? "в реке" : "в озере";
        return wet(pos(x(feet), y(feet) + 1, z(feet))) ? "под водой, " + where : where;
    }

    private int withTop(P feet, List<String> parts, boolean inWater) {
        if (village(feet)) parts.add("в деревне");
        String edge = edgeAt(feet);
        if (!edge.isEmpty() && (!inWater || !waterside(feet))) parts.add(edge);
        if (inWater || waterside(feet)) return 0;
        P water = water(feet);
        if (water == null) return 0;
        int volume = flood(water, WATER_NOT_MORE, this::wet);
        parts.add(volume < PUDDLE ? "у лужи" : volume < POND ? "у пруда"
            : ocean(water, false) ? "у моря" : river(water) ? "у реки" : "у озера");
        return volume;
    }

    final int roof(P feet) {
        int top = Math.min(top(x(feet), z(feet)), y(feet) + 2 + 64);
        int solid = 0;
        for (int h = y(feet) + 2; h < top; h++) {
            if (solid(x(feet), h, z(feet))) solid++;
        }
        return solid;
    }

    private int pit(P feet) {
        int higher = 0;

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    int x = x(feet) + dx * 3;
                    int z = z(feet) + dz * 3;
                    if (loaded(pos(x, y(feet), z))) {
                        boolean stands = top(x, z) >= y(feet) + 2;
                        boolean terrain = land(x, z) >= y(feet) + 2;
                        if (stands && terrain) {
                            higher++;
                        }
                    }
                }
            }
        }

        return higher;
    }

    private P water(P feet) {
        for (P cell : area(feet)) {
            if (loaded(cell) && wet(cell)) {
                return stable(cell);
            }
        }

        return opensWater(feet);
    }

    private P opensWater(P feet) {
        P nearest2 = null;
        double nearest = Double.MAX_VALUE;

        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -8; dz <= 8; dz++) {
                if (dx * dx + dz * dz <= 64) {
                    int x = x(feet) + dx;
                    int z = z(feet) + dz;
                    if (loaded(pos(x, y(feet), z))) {
                        P top = pos(x, surface(x, z) - 1, z);
                        if (y(top) >= y(feet) - 20 && y(top) <= y(feet) + 2 && wet(top)) {
                            double far = dx * dx + dz * dz + (y(top) - y(feet)) * (y(top) - y(feet));
                            if (far < nearest) {
                                nearest2 = top;
                                nearest = far;
                            }
                        }
                    }
                }
            }
        }

        return nearest2;
    }

    private int flood(P began, int bound, Predicate<P> fit) {
        Set<P> was = new HashSet<>();
        ArrayDeque<P> queue = new ArrayDeque<>();
        queue.add(began);
        was.add(began);
        int howMany = 0;

        while (!queue.isEmpty() && howMany < bound) {
            P cell = queue.poll();
            if (loaded(cell) && fit.test(cell)) {
                howMany++;

                for (int[] side : SIDES) {
                    P nearby = pos(x(cell) + side[0], y(cell) + side[1], z(cell) + side[2]);
                    if (was.add(nearby)) {
                        queue.add(nearby);
                    }
                }
            }
        }

        return howMany;
    }

    static boolean underground(int lower, java.util.function.IntSupplier roof) {
        return lower >= GORGE || lower >= MINE_DEEPER && roof.getAsInt() >= MINE_ROOF;
    }
}
