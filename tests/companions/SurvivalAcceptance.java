package net.donila.friend.task;

public final class SurvivalAcceptance {
    private SurvivalAcceptance() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static final class Path extends WaterSearch<Integer, Integer> {
        boolean wet(Integer target, Integer pos) { return pos.equals(target); }
        boolean raining(Integer target, Integer pos) { return pos == -1; }
        Integer offset(Integer pos, int x, int z) { return pos + x + 100 * z; }
        boolean clear(Integer target, Integer pos) { return pos != 1 && pos != 100; }
        Integer stand(Integer target, Integer pos, double height) {
            if (pos == 101) return pos;
            return pos <= 0 && pos >= -10 ? pos : null;
        }
    }

    private static void transfers() {
        check(Landing.score(false, 9.5, true, () -> 0.5) == 9.5, "avoid landing too close");
        check(Landing.score(false, 10, true, () -> 0.5) == 200.5, "approach from companion side");
        check(Landing.score(true, 3, false, () -> 0.5) == 100.5, "short underground radius");
        check(Landing.score(true, 8, true, () -> 0.5) == 42, "prefer nearby tunnels");
        PassageSearch<String> stairs = new PassageSearch<String>() {
            int surface(int x, int z) { return -18; }
            boolean accessible(int x, int y, int z) { return x == -13 && z == 401; }
            String position(int x, int y, int z) { return x + "/" + y + "/" + z; }
            int counts(int x, int y, int z) { return z == 401 && x >= -15 && x <= -13 ? 0 : -1; }
            int floorCost(int x, int y, int z) { return y == x - 5 ? 0 : -1; }
            boolean spills(int x, int y, int z) { return false; }
            boolean heat2(int x, int y, int z) { return false; }
        };
        stairs.start(-15, -20, 401);
        check(!stairs.step2(1) && !stairs.ready(), "respect search budget");
        check(stairs.step2(3) && stairs.toGround(), "climb out via two steps");
        check(stairs.path().equals(java.util.Arrays.asList("-14/-19/401", "-13/-18/401")),
            "negative Y must not include the Z bits of a packed position");
        CatchUp.Trail trail = new CatchUp.Trail();
        java.util.UUID a = new java.util.UUID(1, 2), b = new java.util.UUID(3, 4);
        for (int i = 0; i < 3; i++) check(!trail.recordStep(a, 20 * i, 5 * i, 0), "need three full steps");
        check(trail.recordStep(a, 60, 15, 0), "steady run");
        check(!trail.recordStep(a, 80, 30, 0), "a teleport is not a run");
        check(!trail.recordStep(b, 100, 35, 0), "changed owner");
        check(!trail.recordStep(b, 120, 40, 0), "new trail");
        check(!trail.recordStep(b, 140, 45, 0), "still missing a step");
        check(!trail.recordStep(b, 180, 50, 0), "stale trail");
    }

    private static void supplies() {
        int[] bag = {3, 8, 5};
        check(EquipmentRoutine.strongest(4, 0, bag.length, i -> bag[i], s -> s < 8, s -> s) == 5,
            "skip unusable stronger sword");
        check(EquipmentRoutine.strongest(6, 0, bag.length, i -> bag[i], s -> true, s -> 1) == 6,
            "keep hand on ties");
        check(EquipmentRoutine.strongest(6, 0, bag.length, i -> bag[i], s -> false, s -> 1) == 0,
            "no unlocked weapon");
        check(GiftTracker.probability(2.5, 1.5, 1.5, 1) > GiftTracker.THRESHOLD, "intentional gift");
        check(GiftTracker.probability(0, 0, 0, 0) < GiftTracker.THRESHOLD, "discarded item");
        check(GiftTracker.share2(0, 3, 8) == 1 && GiftTracker.share2(10, 3, 8) == 0, "bounded scores");
    }

    public static void verify() {
        check(EscapeRoute.distanceToSegment(1, 2, 0, 0, 3, 0) == 2
            && EscapeRoute.distanceToSegment(3, 4, 0, 0, 0, 0) == 5, "retreat clearance");
        check("-3:1".equals(EscapeRoute.behindOwner(0, 0, -0.5, 1, 2, 1, (x, z) -> x + ":" + z)),
            "behind owner on negative coordinates");
        check(EscapeRoute.behindOwner(0, 0, 0, 0, 0, 0, (x, z) -> 1) == null, "overlapping threat");
        transfers();
        supplies();
        for (int r = 1; r <= 4; r++) {
            java.util.Set<Integer> visited = new java.util.HashSet<>();
            for (int i = 0; i < 8 * r; i++) {
                int[] cell = ShelterRoutine.onPrepRingShape(r, i);
                check(Math.max(Math.abs(cell[0]), Math.abs(cell[1])) == r, "shelter perimeter");
                check(visited.add(100 * cell[0] + cell[1]), "no repeated perimeter cells");
            }
        }
        Path path = new Path();
        check(path.find(-5, 0, 2, true) == -1, "prefer nearby rain");
        check(path.find(-5, 0, 2, false) == -5, "dry weather");
        check(path.find(-8, 0, 2, false) == -8, "last reachable water");
        check(path.find(-9, 0, 2, false) == null, "bounded search");
        check(path.find(101, 0, 2, false) == null, "blocked diagonal");
    }
}
