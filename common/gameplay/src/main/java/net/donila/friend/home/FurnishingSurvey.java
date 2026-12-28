package net.donila.friend.home;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;

/** Group touching furniture of the same block identity before testing inspection history. */
abstract class FurnishingSurvey<B> {
    abstract B at(int x, int y, int z);
    abstract int signOf(B block);
    abstract HomeEvents.Thing thing(double x, double y, double z, long[] positions, int sign);
    abstract double distance(HomeEvents.Thing item);
    private static final int[][] SIDES = {{0,-1,0},{0,1,0},{0,0,-1},{0,0,1},{-1,0,0},{1,0,0}};

    final List<HomeEvents.Thing> scan(Zones.Zone z2, HomeEvents.Place place3) {
        LinkedHashMap<Long, B> cell2 = new LinkedHashMap<>();
        double x0 = Double.MAX_VALUE;
        double x1 = -Double.MAX_VALUE;
        double z0 = Double.MAX_VALUE;
        double z1 = -Double.MAX_VALUE;

        for (int p = 0; p < z2.x().length; p++) {
            x0 = Math.min(x0, z2.x()[p]);
            x1 = Math.max(x1, z2.x()[p]);
            z0 = Math.min(z0, z2.z()[p]);
            z1 = Math.max(z1, z2.z()[p]);
        }

        int xEnd = (int) Math.ceil(x1);
        int zEnd = (int) Math.ceil(z1);

        for (int y = z2.lower(); y < z2.top(); y++) {
            for (int x = (int)Math.floor(x0); x < xEnd; x++) {
                for (int z = (int)Math.floor(z0); z < zEnd; z++) {
                    if (HomeGuess.inside(z2, x + 0.5, z + 0.5)) {
                        B block = at(x, y, z);
                        if (block != null) cell2.put(PackedPosition.asLong(x, y, z), block);
                    }
                }
            }
        }

        List<HomeEvents.Thing> thing = new ArrayList<>();
        Set<Long> take = new HashSet<>();

        for (java.util.Map.Entry<Long, B> toward : cell2.entrySet()) {
            if (take.add(toward.getKey())) {
                B block = toward.getValue();
                List<Long> own2 = new ArrayList<>();
                ArrayDeque<Long> queue = new ArrayDeque<>();
                own2.add(toward.getKey());
                queue.add(toward.getKey());

                while (!queue.isEmpty()) {
                    long there = queue.removeFirst();

                    for (int[] sides : SIDES) {
                        long nearby = PackedPosition.asLong(PackedPosition.getX(there) + sides[0],
                            PackedPosition.getY(there) + sides[1], PackedPosition.getZ(there) + sides[2]);
                        B there2 = (B)cell2.get(nearby);
                        if (there2 != null && there2 == block && take.add(nearby)) {
                            own2.add(nearby);
                            queue.add(nearby);
                        }
                    }
                }

                int sign = signOf(block);
                long[] where = new long[own2.size()];
                double sx = 0.0;
                double sy = 0.0;
                double sz = 0.0;
                boolean newName = false;

                for (int i = 0; i < where.length; i++) {
                    where[i] = own2.get(i);
                    long cell = where[i];
                    sx += PackedPosition.getX(cell) + 0.5;
                    sy += PackedPosition.getY(cell) + 0.5;
                    sz += PackedPosition.getZ(cell) + 0.5;
                    Integer wasThere = place3.inspects.get(where[i]);
                    newName |= wasThere == null || wasThere != sign;
                }

                if (newName) {
                    thing.add(thing(sx / where.length, sy / where.length, sz / where.length, where, sign));
                }
            }
        }

        thing.sort(java.util.Comparator.comparingDouble(this::distance));
        return thing;
    }
}
