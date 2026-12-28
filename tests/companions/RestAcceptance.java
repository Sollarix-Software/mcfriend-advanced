package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import net.donila.friend.task.Sights.Landmark;
import net.donila.friend.task.Sights.Notable;
import net.donila.friend.task.Sights.Thing;

public final class RestAcceptance {
    private RestAcceptance() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static final class SurveyGrid extends SightSurvey<Integer, Integer, Integer, Integer> {
        int blocks;
        int draws;

        int minY(Integer world) { return -1; }
        int maxY(Integer world) { return 0; }
        Integer loaded(Integer world, int cx, int cz) { return cx == 0 && cz == 0 ? null : cx; }
        Integer section(Integer chunk, int sy) { return sy; }
        boolean mayContain(Integer section, Predicate<Integer> match) { return match.test(0); }
        Integer state(Integer section, int x, int y, int z) {
            blocks++;
            check(y == (section == 0 ? 0 : 15) && x >= 0 && x < 16 && z >= 0 && z < 16, "local coordinates");
            return section;
        }
        boolean leaves(Integer block) { return block == 0; }
        boolean water(Integer block) { return false; }
        int light(Integer block) { return 11; }
        boolean flower(Integer block) { return false; }
        boolean ore(Integer block) { return false; }
        boolean curious(Integer block) { return true; }
        Notable notable(Landmark kind, int x, int y, int z) { return new Notable(kind, null); }
        Thing thing(Integer block, int x, int y, int z) { return new Thing(x + "," + y + "," + z, null, null); }

        void verifyScan() {
            List<Notable> picked = landmarks(0, 0, 0, 0, 9, 10, bound -> {
                draws++;
                return bound % 2 == 0 ? 0 : bound - 1;
            });
            // Two 19 x 19 layers, each missing a 10 x 10 quadrant. The first 12 need no draw.
            check(picked.size() == 24 && picked.get(0).kind() == Landmark.LIGHT_N
                && picked.get(12).kind() == Landmark.LEAF && draws == 2 * (361 - 100 - 12), "landmark sampling");
            blocks = 0;
            List<Thing> found = new ArrayList<>();
            found.add(null);
            collect(0, 0, 0, 0, 9, 10, found);
            check(found.size() == 256 && blocks == 255 && found.get(1).what().equals("-9,-1,-9")
                && found.get(82).what().equals("-9,0,-9"), "survey order and shared limit");
            List<Integer> points = Arrays.asList(-2, 3);
            check(!visible(View.AHEAD, points, 0, p -> 0, p -> p, p -> true, p -> p < 0)
                && visible(View.AHEAD, points, 0, p -> 0, p -> p, p -> false, p -> true)
                && !visible(View.CONE, points, 0, p -> 0, p -> p, p -> false, p -> true)
                && visible(View.ANY, points, 0, p -> 0, p -> p, p -> false, p -> true), "visibility modes");
        }
    }

    private static final class ExitGrid extends ShelterPaths<Integer> {
        boolean open;
        int maxX = 1;
        int x(Integer p) { return p; }
        int y(Integer p) { return 0; }
        int z(Integer p) { return 0; }
        Integer pos(int x, int y, int z) { return y == 0 && z == 0 ? x : -2; }
        boolean loaded(int x, int z) { return x <= maxX; }
        int top(int x, int z) { return 1; }
        boolean stands(Integer p, double height) { return p == 0 || p == 1; }
        boolean emptyFluid(Integer p) { return true; }
        boolean dry(Integer p) { return true; }
        boolean roof(Integer p) { return !open || p != 1; }
        boolean climber(Integer p) { return false; }
        boolean passable(Integer p) { return true; }
    }

    private static void exits() {
        ExitGrid grid = new ExitGrid();
        java.util.Set<Integer> blocked = new java.util.HashSet<>();
        check(!grid.exit(blocked, 0, 1.8) && blocked.size() == 1 && blocked.contains(0), "unloaded border caches only origin");
        blocked.clear();
        grid.maxX = 2;
        check(!grid.exit(blocked, 0, 1.8) && blocked.contains(1), "sealed shelter caches connected floor");
        blocked.clear();
        grid.open = true;
        check(grid.exit(blocked, 0, 1.8) && blocked.isEmpty(), "reachable outdoor cell");
        check(grid.pillar(0, 1, 0, 1.8) == 1, "find the dry floor below an obstructed height");
    }

    public static void verify() {
        exits();
        new SurveyGrid().verifyScan();
        Sleep sleep = new Sleep();
        check(sleep.rank() == 3 && !sleep.occupiedBed(), "idle bed");
        sleep.grumbling = 0;
        check(sleep.rank() == 15 && sleep.occupiedBed(), "occupied bed priority");
        sleep.layDown = true;
        check(sleep.rank() == 50 && "спит".equals(sleep.doing()), "sleep priority");
        check(Sleep.wakeDelay(2.99, false, false) == 200, "exhaustion");
        check(Sleep.wakeDelay(9, true, true) == 200, "exhaustion when woken");
        check(Sleep.wakeDelay(3, false, true) == 1200, "ordinary rest");
        check(Sleep.wakeDelay(9, false, true) == -1, "wait for morning");
        check(Sleep.wakeDelay(9, false, false) == 1200, "ordinary wake");
        check(Sleep.reportHit(false, false) && Sleep.reportHit(false, true), "hit reaction");
        check(Sleep.reportHit(true, true) && !Sleep.reportHit(true, false), "third hit reaction");

        NothingToDo idle = new NothingToDo();
        check(idle.phase == IdleRoutine.Phase.REST && !idle.home2, "initial rest");
        idle.phase = IdleRoutine.Phase.WANDER;
        idle.waitNights = true;
        check("ждёт ночи у кровати · бродит".equals(idle.doing()), "bed leash");
        check(new NothingToDo(true).home2, "home routine");
        check(IdleRoutine.pauseTicks(1) == 40 && IdleRoutine.pauseTicks(4) == 320
            && IdleRoutine.pauseTicks(5) == 600 && IdleRoutine.pauseTicks(40) == 600, "retry cap");
        check(IdleRoutine.readyToWalk(-15, 1) && !IdleRoutine.readyToWalk(16, 39)
            && IdleRoutine.readyToWalk(-170, 40), "walk after turning or timeout");
        check(CampRest.inRange(6.0) && !CampRest.inRange(6.001) && !CampRest.inRange(8.0), "camp entry and exit distance");
        check(MineBedReturn.firstBed(4, slot -> slot == 1 || slot == 3) == 1, "return first available bed");
        check(MineBedReturn.firstBed(3, slot -> false) == -1, "no borrowed bed");
        check(!CampRest.healingTick(159, 240, 0) && !CampRest.healingTick(160, 241, 0)
            && CampRest.healingTick(160, 240, 9) && !CampRest.healingTick(240, 320, 10), "camp heal limits");
        check(!GazeResponse.insideView(0, 0) && GazeResponse.insideView(16, 16)
            && !GazeResponse.insideView(17, 17) && !GazeResponse.insideView(8, 7), "view range and angle");
        check(GazeResponse.swings(new float[]{178, -178, 179}, 3) == 0
            && GazeResponse.swings(new float[]{0, 17, -17, 0}, 4) == 3, "yaw wrap and gestures");
        check(SleepCycle.breakStage(0) == 0 && SleepCycle.breakStage(15) == 5
            && SleepCycle.breakStage(30) == 9, "bed breaking stages");
        for (int radius = 0; radius <= 5; radius++) {
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (int i = 0; i < Math.max(1, radius * 8); i++) {
                int[] point = ShelterSearch.onPrepRingShape(radius, i);
                check(Math.max(Math.abs(point[0]), Math.abs(point[1])) == radius
                    && seen.add(point[0] + "," + point[1]), "unique shelter candidates");
            }
        }
        check(SurveyPattern.weight(Sights.Landmark.ORE, false) == 3
            && SurveyPattern.weight(Sights.Landmark.LIGHT_N, true) == 4
            && SurveyPattern.weight(Sights.Landmark.LIGHT_N, false) == 2
            && SurveyPattern.weight(Sights.Landmark.FLOWER, false) == 2
            && SurveyPattern.weight(Sights.Landmark.WATER, true) == 1
            && SurveyPattern.weight(Sights.Landmark.LEAF, false) == 1, "landmark weights");
        System.out.println("CI_REST_OK");
    }
}
