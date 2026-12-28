package net.donila.friend.task;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** The reverse probe uses a different vertical order to account for drops. */
abstract class RoadProbe<W, P> {
    abstract Spots.Columns columns(W world);
    abstract P offset(P pos, int x, int y, int z);
    abstract int x(P pos);
    abstract int y(P pos);
    abstract int z(P pos);
    abstract boolean fits(W world, P pos, double height, boolean water);
    abstract boolean standable(W world, P pos, double height);
    abstract boolean climbable(W world, P pos);
    private static final int[] TOWARD_YOU_DAT = new int[]{0, -1, 1, 2, 3};
    private static final int[] OFF_FROM_HIM = new int[]{0, 1, -1, -2, -3};
    private static final int SPACE = 512;
    private static final int[][] SIDES = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    final Road.Answer check(W world3, P your, P HIS, double growth) {
        if (standable(world3, your, growth) && standable(world3, HIS, growth)) {
            Road.Result fromThere = probe(world3, your, growth, TOWARD_YOU_DAT, SPACE, true, cell -> true, cell -> nearby(cell, HIS));
            if (fromThere == Road.Result.CLOSES) {
                return Road.Answer.NO;
            } else if (fromThere == Road.Result.STEPPED_TO) {
                return Road.Answer.EXISTS;
            } else {
                return probe(world3, HIS, growth, OFF_FROM_HIM, SPACE, true, cell -> true, cell -> nearby(cell, your)) == Road.Result.CLOSES
                    ? Road.Answer.NO
                    : Road.Answer.EXISTS;
            }
        } else {
            return Road.Answer.NOT_UNDERSTAND;
        }
    }

    private boolean nearby(P cell, P goals2) {
        return x(cell) == x(goals2) && z(cell) == z(goals2) && Math.abs(y(cell) - y(goals2)) <= 1;
    }

    final Road.Result probe(W world3, P offFrom, double growth, int[] step, int bound, boolean water, Predicate<P> may, Predicate<P> goals2) {
        Spots.Columns columns = columns(world3);
        ArrayDeque<P> queue = new ArrayDeque<>(List.of(offFrom));
        Set<P> were = new HashSet<>(List.of(offFrom));

        while (!queue.isEmpty()) {
            P here = queue.poll();

            for (int[] with : SIDES) {
                int x = x(here) + with[0];
                int z = z(here) + with[1];
                if (may.test(offset(here, with[0], 0, with[1]))) {
                    if (!columns.loaded(x, z)) {
                        return Road.Result.OPENS;
                    }

                    for (int dy : step) {
                        P thereTo = offset(here, with[0], dy, with[1]);
                        if (fits(world3, thereTo, growth, water) && were.add(thereTo)) {
                            if (goals2.test(thereTo)) {
                                return Road.Result.STEPPED_TO;
                            }

                            queue.add(thereTo);
                        }
                    }
                }
            }

            for (P thereTo : List.of(offset(here, 0, 1, 0), offset(here, 0, -1, 0))) {
                if ((climbable(world3, here) || climbable(world3, thereTo)) && fits(world3, thereTo, growth, water) && were.add(thereTo)) {
                    if (goals2.test(thereTo)) {
                        return Road.Result.STEPPED_TO;
                    }

                    queue.add(thereTo);
                }
            }

            if (were.size() >= bound) {
                return Road.Result.OPENS;
            }
        }

        return Road.Result.CLOSES;
    }

}
