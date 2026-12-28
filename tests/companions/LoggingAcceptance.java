package net.donila.friend.task;

import java.util.UUID;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.wood.Axes;
import net.donila.friend.wood.Request;

public final class LoggingAcceptance {
    private LoggingAcceptance() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void planting() {
        int[] ticks = {1200, 1800, 2400, 3000, 3600, 3600};
        for (int trees = 1; trees <= ticks.length; trees++) {
            check(ForSaplings.gatherTicks(trees) == ticks[trees - 1], "sapling collection time for " + trees + " trees");
        }
        PlantsGrove planting = new PlantsGrove();
        check(PlantsGrove.TAKE.equals(planting.name()) && "take".equals(planting.doing()), "initial planting stage");
        ForSaplings gathering = new ForSaplings();
        check(ForSaplings.NAME.equals(gathering.name()) && gathering.doing().isEmpty(), "initial gathering stage");
        Planter planter = new Planter();
        check(planter.empty() && planter.tick(null, null) && planter.planted() == 0, "empty planting plan");
    }

    private static void history() {
        net.donila.friend.wood.ChopHistory<Long, String> history = new net.donila.friend.wood.ChopHistory<>(Long::longValue);
        UUID owner = new UUID(0, 1);
        history.record(owner, 1L, "oak");
        history.record(owner, 601L, "birch");
        check(history.started(owner) == 1L, "600 ticks still in series");
        for (long i = 1202; i < 1243; i++) history.record(owner, i, "wood" + i);
        history.record(owner, 1243L, "wood1241");
        check(history.started(owner) == 1202 && history.last(owner) == 1243 && history.count(owner) == 40, "new series and capped log");
        check(history.kinds(owner).equals(java.util.Arrays.asList("wood1241", "wood1242", "wood1240", "wood1239", "wood1238")),
            "five unique recent species");
        check(history.forget(owner) && history.last(owner) == null && history.started(owner) == -1L
                && history.kinds(owner).size() == 5 && !history.forget(owner), "forget cuts but keep species");
    }

    public static void verify() {
        history();
        planting();
        WoodStock positions = new WoodStock();
        UUID owner = UUID.randomUUID();
        Request order = new Request(owner, positions.position(27L));
        order.step2 = Request.Step.DESCENT;
        order.tree = positions.position(128L);
        order.chest = positions.position(42L);
        order.inChest = 9;
        order.howMany = 32;
        order.chopped = 17;
        order.waitDescentTo = 333L;
        order.cannot.add(36L);
        order.logTree.add(128L);
        order.pillar2.add(order.tree);
        order.bridge.add(order.fromWhere);
        order.pit.add(order.chest);
        Request restored = Request.load(order.save());
        check(owner.equals(restored.whose) && restored.step2 == order.step2 && restored.go2(), "logging owner and stage");
        check(restored.howMany == 32 && restored.chopped == 17 && restored.waitDescentTo == 333L, "logging progress");
        check(restored.cannot.equals(order.cannot) && restored.logTree.equals(order.logTree), "logging tree memory");
        check(restored.pillar2.equals(order.pillar2) && restored.bridge.equals(order.bridge)
                && restored.pit.equals(order.pit) && Wood.onPrepHeight(restored), "logging descent");
        check(restored.inChest == 9 && order.chest.equals(restored.chest), "logging delivery");

        CompanionTag legacy = new CompanionTag();
        legacy.putUuid("who", owner);
        legacy.putLong("from", 27L);
        legacy.putString("step", "AT_MET");
        restored = Request.load(legacy.value());
        check(!restored.go2() && restored.youDat == -1 && restored.notEarly == -1L
                && restored.waitDescentTo == -1L, "legacy logging defaults");
        legacy.putString("step", "unknown");
        check(Request.load(legacy.value()).step2 == Request.Step.SEARCH, "unknown logging stage");
        check(Axes.howMany(1, 128) == 16 && Axes.howMany(4, 128) == 32
                && Axes.howMany(5, 128) == 128, "axe quotas");
        Grove grove = new Grove();
        grove.hold(80L);
        check(grove.hold2(139L) && !grove.hold2(140L), "grove hold interval");
        check(Grove.cells(12, 7) == 6 && TimberSupplies.seedCount(7, 2, true) == 4
                && TimberSupplies.seedCount(7, 2, false) == 2, "one dark oak needs four saplings");
        check(Grove.canPlant(true, false, 5) && !Grove.canPlant(true, true, 6)
                && !Grove.stopPlanting(false, false, 3) && Grove.stopPlanting(false, false, 2),
                "grove departure and return thresholds");
        check(LoggingTask.bridgeX(-2, 2) == -1 && LoggingTask.bridgeX(1, -3) == 0,
                "bridge prefers the longer axis and breaks ties along X");
        check(LoggingTask.canAssist(100L, 2, 576, false)
                && !LoggingTask.canAssist(101L, 2, 576, false)
                && !LoggingTask.canAssist(100L, 3, 576, false)
                && !LoggingTask.canAssist(100L, 2, 577, false)
                && !LoggingTask.canAssist(1L, 0, 0, true), "logging assistance eligibility");
        check(PillarWatch.reaches(true, 1, 4, 6)
                && !PillarWatch.reaches(false, 2, 3, 2)
                && PillarWatch.reaches(false, 0, 3, 1), "logging pillar threats");
        check(ForestTerrain.standCost(1, 25) < ForestTerrain.standCost(2, 1),
                "stand close to the trunk before minimizing walking distance");

        CompanionTag saved = new CompanionTag();
        saved.putLong("РощаУгол", 128L);
        saved.putIntArray("РощаВерх", new int[399]);
        saved.putBoolean("РощаСажал", true);
        grove.readIt(saved.value(), 500L);
        check(!grove.exists(), "incomplete grove terrain");
        saved.putIntArray("РощаВерх", new int[400]);
        CompanionTag felled = new CompanionTag();
        felled.putLong("Низ", 42L);
        felled.putLong("Когда", 600L);
        felled.putInt("Заходов", 1);
        felled.putDouble("X1", 15.5);
        saved.putChildren("РощаСрубленные", java.util.Collections.singletonList(felled));
        grove.readIt(saved.value(), 500L);
        check(grove.exists() && grove.corner2().equals(positions.position(128L)), "restored grove");
        CompanionTag copy = new CompanionTag();
        grove.saved(copy.value());
        CompanionTag tree = copy.children("РощаСрубленные").get(0);
        check(tree.getLong("Когда") == 500L && tree.getInt("Заходов") == 1
                && tree.getDouble("X1") == 15.5 && tree.getLong("Низ") == 42L, "restored collection pass");
    }
}
