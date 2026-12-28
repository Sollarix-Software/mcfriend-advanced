package net.donila.friend.task;

public final class BedChoiceAcceptance {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void verify() {
        check(!SleepCycle.sleepTime(12541) && SleepCycle.sleepTime(12542) && !SleepCycle.sleepTime(23460)
                && SleepCycle.sleepTime(24000 + 12542), "sleep bounds");
        SleepCycle.BedSearch<Integer> beds = new SleepCycle.BedSearch<Integer>() {
            Integer closest(Integer center, int radius, boolean taken, java.util.function.Predicate<Integer> accepts) {
                for (int p = 1; p < 6; p++) if (accepts.test(p)) return p;
                return null;
            }
            boolean free(Integer p) { return p < 5; }
            boolean villager(Integer p) { return p == 5; }
            boolean reachable(Integer p) { return p != 2; }
            boolean yielded(Integer p, long now) { return p == 3 && now < 100; }
        };
        check(beds.alternative(1, 5, () -> 20) == 4, "vacant before villager");
        check(beds.alternative(1, 4, () -> 100) == 4, "paired bed first");
        check(beds.afterYield(1, 100, p -> false) == 3, "expired yield");
        check(beds.afterYield(1, 99, p -> p == 4) == null, "unreachable and failed beds");
        check(beds.villagerBed(1, 10, java.util.Collections.singleton(5), 1) == null, "player's bed");
        check(IdleRoutine.heard(false, 12, true, () -> false, false, false, false, false)
                && !IdleRoutine.heard(false, 12, true, () -> true, false, false, false, false), "TNT sound");
        int[] focus = {0};
        GazeRules.trackPoint(1, 2, (a, b) -> 1E-4, value -> focus[0]++);
        GazeRules.trackPoint(1, 2, (a, b) -> .01, value -> focus[0]++);
        check(focus[0] == 1, "gaze jitter");
        check(HomeDefence.openingClear(java.util.Collections.emptyList(), java.util.Arrays.asList(1, 2), x -> x == 2)
                && !HomeDefence.openingClear(java.util.Collections.singletonList(1), java.util.Arrays.asList(1, 2), x -> x == 2),
                "entrance takes precedence over openings");
    }
}
