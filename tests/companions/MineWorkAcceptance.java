package net.donila.friend.task;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.donila.friend.platform.CompanionTag;

/** Checks the real shared decisions without booting a client or creating a world. */
public final class MineWorkAcceptance {
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void verify() {
        require(!VeinWork.timedOut(300, 60) && VeinWork.timedOut(301, 60),
            "allow all 240 ticks for vein approach and reset the deadline after progress");

        MineLighting light = new MineLighting();
        require(!light.place(0, () -> false) && light.place(1, () -> true), "failed torch placement may retry immediately");
        require(!light.ready(20) && light.ready(21), "delay starts on success");
        require(MineLighting.planned(16, 1, -4, 0) && MineLighting.planned(64, 0, 0, 1)
            && !MineLighting.planned(17, 0, -4, 0) && !MineLighting.planned(0, 2, 4, 0), "protect branches and corridors");

        // The only legal route must travel exactly three flat cells before descending.
        for (int flat : new int[]{3, 4}) {
            StairRoute<Integer> route = new StairRoute<Integer>(100, 64, -35, 0, 63) {
                Integer pos(int x, int y, int z) { return x; }
                int danger(int x, int y, int z) { return 0; }
                int counts(int x, int y, int z, int height) {
                    if (z != -35 || x <= 100) return -1;
                    return (y == 64 && x <= 100 + flat) || (y == 63 && x == 101 + flat) ? 0 : -1;
                }
            };
            require(!route.step2(1), "search must resume between ticks");
            require(route.step2(1000), "bounded test route must finish");
            if (flat == 3) require(route.toGoals() && route.path().equals(Arrays.asList(101,102,103,104)), "three flat steps before descent");
            else require(!route.toGoals() && route.path() == null, "never chain a fourth flat step");
        }

        require(MineInvitation.phrase("mine", 6, "mcfriend.ask.mine.6").equals("mcfriend.ask.mine.1"),
            "wrap repeated invitation");
        require(MineInvitation.phrase("fight", 6, "mcfriend.ask.mine.6").equals("mcfriend.ask.fight.6"),
            "separate invitation groups");
        Mine descent = new Mine();
        descent.asked();
        require(!descent.waitLong(20) && !descent.waitLong(419) && descent.waitLong(420), "20-second answer window");
        descent.askedAgain();
        require(!descent.waitLong(450), "cancelled question");
        CompanionTag old = new CompanionTag();
        old.putBoolean("ШахтаВместе", true);
        old.putLong("СамНочьДраки", 45L);
        old.putLong("ШахтаВход", 987654321L);
        descent.readMine(old);
        require(descent.locked(), "preserve shared descent after reload");
        CompanionTag saved = new CompanionTag();
        descent.writeMine(saved);
        require(saved.getLong("СамНочьДраки") == 45L && saved.getLong("ШахтаВход") == 987654321L
            && saved.getLong("ШахтаЖдатьДо") == -1L, "entry, remembered training and absent legacy timers");
        require(LandmarkSurvey.dungeon2("minecraft:spider") && !LandmarkSurvey.dungeon2("minecraft:cave_spider")
            && !LandmarkSurvey.dungeon2(null), "distinguish dungeon spawners from mineshaft spiders");

        List<List<Integer>> history = new java.util.ArrayList<>();
        List<Integer> door = Arrays.asList(1, 2, 3);
        require(!BurrowPlan.reopen(door, block -> block != 1, blocks -> history.add(new java.util.ArrayList<>(blocks)),
            block -> block == 2), "only one owned block can be opened per tick");
        require(history.equals(Arrays.asList(Arrays.asList(2, 3), Collections.singletonList(3))),
            "skip a replaced block and save the remaining exit");
        require(!BurrowPlan.reopen(history.get(1), block -> true, blocks -> {}, block -> false),
            "unfinished mining keeps the exit closed");
        require(BurrowPlan.reopen(door, block -> false, blocks -> {}, block -> {
            throw new AssertionError("never dig blocks placed by someone else");
        }), "replaced entrance is no longer ours to mine");

        require(MineTunnels.possibleExit(-3, -1) && MineTunnels.possibleExit(6, 0)
            && !MineTunnels.possibleExit(7, 0) && !MineTunnels.possibleExit(0, -2),
            "exit must be reachable and stand on the surface");
        require(MineTunnels.canContinueStairs(0, 0) && MineTunnels.canContinueStairs(1, 1)
            && !MineTunnels.canContinueStairs(-1, 0) && !MineTunnels.canContinueStairs(0, 2)
            && !MineTunnels.canContinueStairs(0, -1), "replan disconnected, steep or rising mine steps");

        AscentWatch watch = new AscentWatch();
        int[] turns = {0, 1, 3, 2};
        for (int i = 0; i < turns.length; i++) {
            require(AscentWatch.direction(0, i, d -> (d + 1) % 4) == turns[i], "stair direction");
        }
        require(watch.track(0, 10, true) == AscentWatch.Progress.RESET, "first step");
        for (int n = 1; n <= 3; n++) {
            int start = (n - 1) * 601;
            for (int i = 1; i <= 600; i++) {
                require(watch.track(start + i, 11, false) == AscentWatch.Progress.CONTINUE, "jump is not a landing");
            }
            require(watch.track(start + 601, 10, true) == (n == 3 ? AscentWatch.Progress.ABANDON
                : AscentWatch.Progress.TURN), "stall limit");
        }
        watch.resume(false);
        require(watch.track(1, 2, true) == AscentWatch.Progress.RESET, "new journey");
        for (int i = 2; i < 1000; i++) {
            require(watch.track(i, 2 + i / 500, true) == AscentWatch.Progress.CONTINUE, "climbing resets delay");
        }
        require(watch.track(1020, 5, true) == AscentWatch.Progress.RESET, "interrupted staircase");
        require(watch.tool(7, 20, false, true) == AscentWatch.Tool.NONE, "can climb without digging");
        require(watch.tool(7, 21, false, false) == AscentWatch.Tool.WAIT, "request cadence");
        require(watch.tool(7, 40, false, false) == AscentWatch.Tool.ASK, "lost pickaxe");
        require(watch.tool(7, 60, false, false) == AscentWatch.Tool.ASK, "retry unsuccessful speech");
        watch.asked();
        require(watch.tool(7, 80, false, false) == AscentWatch.Tool.WAIT, "avoid duplicate requests");
        require(watch.tool(7, 81, true, false) == AscentWatch.Tool.RESUMED, "new pickaxe");
        require(watch.tool(7, 100, false, false) == AscentWatch.Tool.ASK, "second break");
        watch.asked();
        require(watch.tool(8, 120, false, false) == AscentWatch.Tool.ASK, "new expedition");

        List<Integer> steps = Arrays.asList(0, 1, 2, 3, 4, 5, 6, 7, 8, 9);
        require(MineRetreat.candidates(steps, true, 4, 2, -1, 6, true)
            .equals(Arrays.asList(2, 1, 7, 0, 9, 4, 6)), "escape from cave under arrows");
        require(MineRetreat.candidates(steps, false, null, null, 5, -1, false)
            .equals(Arrays.asList(0, 9)), "normal retreat in tunnel");
        require(MineRetreat.safest(Arrays.asList(0, 5, 7), true, p -> p == 7 ? steps : Collections.singletonList(p),
            p -> p == 7 ? -1 : p) == 5, "avoid interception and long exposed path");
        require(MineRetreat.safest(Arrays.asList(5, 7), false, Collections::singletonList,
            p -> p == 7 ? -1 : p) == 7, "prefer unreachable by hostile");
        MineRetreat<Integer> retreat = new MineRetreat<>();
        UUID id = new UUID(0, 1);
        for (int i = 1; i <= 3; i++) {
            retreat.started(id, 4);
            require(retreat.failed(id, i, false, false) == (i == 3), "unreachable retreat");
        }
        require(retreat.paused(id, 202) && !retreat.paused(id, 203), "retry after 200 ticks");
        require(!retreat.paused(new UUID(0, 2), 3), "independent companions");
        require(OreExtraction.absentTicks(true, false, 600) == 0, "solo mining ignores owner distance");
        require(OreExtraction.absentTicks(false, true, 600) == 0, "owner returned");
        require(OreExtraction.absentTicks(false, false, 600) == 601, "owner timeout");
        require(!Worksite.expired(true, 600) && Worksite.expired(true, 601), "dig timeout");
        require(!Worksite.expired(false, 1200) && Worksite.expired(false, 1201), "approach timeout");
    }
}
