package net.donila.friend.move;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.Collections;

public final class HeatAcceptance {
    private HeatAcceptance() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static final class Floor extends HeatMap<Integer, Integer> {
        boolean hole;
        Floor(boolean hot) { super(hot); }
        long sectionKey(int x, int y, int z) { return x + 100 * y + 10000 * z; }
        int x(long packed) { return (int)packed; }
        int y(long packed) { return 0; }
        int z(long packed) { return 0; }
        long packed(Integer pos) { return pos; }
        long[] sources(int x, int y, int z) { return x == 0 && y == 0 && z == 0 ? new long[]{15} : NOTHING; }
        boolean open(int x, int y, int z) { return x < 18; }
        Integer below(Integer pos) { return pos - 100; }
        boolean holds(Integer pos) { return pos >= 0 || hole; }
        Iterable<Integer> horizontal() { return Collections.singletonList(1); }
        Integer relative(Integer pos, Integer side) { return pos + side; }
    }

    public static void verify() {
        check(BreakCost.cost(-1, 1) == BreakCost.IMPOSSIBLE && BreakCost.cost(0, BreakCost.IMPOSSIBLE) == 0,
            "protected and instant blocks");
        check(BreakCost.speedCost(1, 10, 1, true, true) == 30 && BreakCost.speedCost(2, 3, 1, false, false) == 100,
            "efficiency threshold and airborne penalty");
        check(ThreatDistance.cost(16, 3) == 0 && ThreatDistance.cost(15, 3) == 6, "threat range");

        Object world = new Object();
        RouteSnapshot.Cache<Object, String> cache = new RouteSnapshot.Cache<>();
        RouteColumns<Object, RouteSnapshot.Column<String>> columns = cache.around(world, Runnable::run, -1, 0, 20,
            (w, x, z) -> x == -1 && z == 0
                ? new RouteSnapshot.Column<>(new String[]{"stone", null}, (dx, dz) -> dx - dz) : null);
        RouteSnapshot<Object, String, String> snapshot =
            new RouteSnapshot<Object, String, String>(columns, -16, 32, false, "air", "barrier") {
                String read(String section, int x, int y, int z) { return section + x + "/" + y + "/" + z; }
            };
        check(snapshot.block(-1, -1, 0).equals("stone15/15/0") && snapshot.top(-1, 0) == 16,
            "negative section indices and height map");
        check(snapshot.block(-1, 0, 0).equals("air") && snapshot.block(0, -17, 0).equals("air"),
            "empty section and world limits");
        check(snapshot.block(0, -1, 0).equals("barrier") && snapshot.unknown() == 1 && snapshot.size() == 1,
            "an uncaptured column blocks the route");

        int[] inspected = new int[1];
        WaterSpread.Scan<Integer, Integer> water = new WaterSpread.Scan<Integer, Integer>() {
            boolean chunk(int x, int z) { return true; }
            boolean section(int y) { return true; }
            Flow<Integer> scheduled(int x, int y, int z) {
                check(Math.abs(x + 1) <= 8 && Math.abs(y) <= 8 && Math.abs(z - 15) <= 8, "water scan bounds");
                inspected[0]++;
                return x == -9 && y == -8 && z == 23 ? new Flow<>(0, 8, true) : null;
            }
            Integer offset(Integer p, int x, int y, int z) { return p + x + 100*y + 10000*z; }
            Iterable<Integer> horizontal() { return Collections.singletonList(1); }
            Integer relative(Integer p, Integer side) { return p + side; }
            long key(Integer p) { return p; }
            boolean holds(Integer p) { return p > 0 && p <= 10 || p < 0 && p % 100 == 0; }
            boolean open(Integer p) { return p >= 0 && p < 20; }
        };
        check(water.scan(-1, 0, 15).get(0L) == 0 && inspected[0] == 17 * 17 * 17, "inclusive water scan");
        check(WaterSpread.cost(0, 2) == 20 && WaterSpread.cost(2, 2) == 4 && WaterSpread.cost(3, 2) == 0,
            "water risk bands");
        java.util.Map<Long, Byte> wet = water.forecast(Collections.singletonList(new WaterSpread.Flow<>(0, 1, true)));
        check(wet.containsKey(-800L) && !wet.containsKey(-900L), "water falls eight cells");
        check(wet.get(7L) == 0 && wet.get(8L) == 1 && wet.get(9L) == 2 && !wet.containsKey(10L), "water source and two risk bands");
        wet = water.forecast(Collections.singletonList(new WaterSpread.Flow<>(0, 6, false)));
        check(wet.get(1L) == 1 && wet.get(-100L) == 0, "falling stream does not spread sideways");

        Floor floor = new Floor(false);
        long[] heat = floor.collect(99, -1, 0, 0, new HeatMap.Section<Integer>() {
            boolean hot(int x, int y, int z) { return x >= 14 && y == 0 && z == 0; }
            Integer position(int x, int y, int z) { return x; }
            boolean lava() { return true; }
            boolean buried(Integer cell) { return cell == -2; }
            HeatMap.Flow<Integer> flow(Integer cell) { return new HeatMap.Flow<>(cell, 1, false); }
        });
        check(heat.length == 1 && heat[0] == -1, "buried lava excluded at negative X");
        check(floor.heat(15, 0, 0) == 0, "lava cell");
        check(floor.heat(16, 0, 0) == 1, "heat crosses section boundary");
        check(floor.heat(18, 0, 0) == HeatMap.COLD, "solid wall");
        check(HeatMap.cost(0, 2) == 200 && HeatMap.cost(4, 2) == 0, "route cost");
        LongArrayList cells = new LongArrayList();
        floor.spread(Collections.singletonList(new HeatMap.Flow<>(0, 8, true)), cells);
        check(cells.size() == 2 && cells.getLong(1) == 2, "normal spread");
        cells.clear();
        new Floor(true).spread(Collections.singletonList(new HeatMap.Flow<>(0, 8, true)), cells);
        check(cells.size() == 6, "ultrawarm spread");
        cells.clear();
        floor.hole = true;
        floor.spread(Collections.singletonList(new HeatMap.Flow<>(0, 8, false)), cells);
        check(cells.size() == 2 && cells.getLong(1) == -200, "downward flow takes precedence");
    }
}
