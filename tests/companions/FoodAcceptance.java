package net.donila.friend.task;

import java.util.Arrays;
import java.util.Collections;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.task.MealRoutine.Plan;

public final class FoodAcceptance {
    // The eight cells around the animal form a ring at radius two.
    private static final class PenGrid extends FoodSearch<FoodSearch.Cell, Integer, Integer> {
        Iterable<Integer> horizontal() { return Arrays.asList(-1, 1, -128, 128); }
        Integer offset(Integer pos, Integer dir) { return pos + dir; }
        int x(Integer pos) { return Math.floorMod(pos + 64, 128) - 64; }
        int z(Integer pos) { return Math.floorDiv(pos + 64, 128); }
        int manhattan(Integer a, Integer b) { return Math.abs(x(a) - x(b)) + Math.abs(z(a) - z(b)); }
        Cell cell(Cell edge, Integer pos) { return manhattan(pos, 0) >= 2 ? edge : Cell.OPEN; }

        Iterable<Integer> positions(int a, int b, int c, int d, int e, int f) { return Collections.emptyList(); }
        boolean storage(Cell world, Integer pos) { throw new AssertionError(); }
        boolean hasFood(Cell world, HomeMemory.Home home, Integer pos) { throw new AssertionError(); }
        double distanceSquared(BoryaEntity who, Integer pos) { throw new AssertionError(); }
        Integer copy(Integer pos) { return pos; }
    }

    private static void hungerState() {
        Hunger hunger = new Hunger();
        CompanionTag old = new CompanionTag();
        old.putLong("ГолодПросилВ", 120);
        old.putLong("ГолодБезТебяС", 23);
        old.putBoolean("ГолодЖдалТебя", true);
        old.putBoolean("ГолодСообщил", true);
        hunger.readHunger(old, 100);
        CompanionTag saved = new CompanionTag();
        hunger.writeHunger(saved);
        if (saved.getLong("ГолодПросилВ") != 100 || saved.getLong("ГолодБезТебяС") != 23
                || !saved.getBoolean("ГолодЖдалТебя") || !saved.getBoolean("ГолодСообщил"))
            throw new AssertionError("saved hunger state or future clock");
        hunger.readHunger(new CompanionTag(), 100);
        hunger.writeHunger(saved);
        if (saved.getLong("ГолодПросилВ") != -1 || saved.getLong("ГолодБезТебяС") != -1
                || saved.getBoolean("ГолодЖдалТебя") || saved.getBoolean("ГолодСообщил"))
            throw new AssertionError("world predating saved hunger");
    }

    public static void verify() {
        hungerState();
        if (MealRoutine.readyToGive(4, "На, держи!", true)
                || !MealRoutine.readyToGive(5, "На, держи!", true)
                || MealRoutine.readyToGive(99, "Наконец нашёл!", true)
                || !MealRoutine.readyToGive(100, null, true)
                || !MealRoutine.readyToGive(5, null, false))
            throw new AssertionError("meal handover timing or word boundaries");

        if (MealRoutine.giveCount(-1, 16) != 16 || MealRoutine.giveCount(3, 16) != 3
                || MealRoutine.giveCount(8, 2) != 2 || MealRoutine.giveCount(0, 5) != 0)
            throw new AssertionError("meal handover quantity");

        if (!MealRoutine.orderActive(true, 12000L, false)
                || MealRoutine.orderActive(true, 12001L, false)
                || !MealRoutine.orderActive(true, 12001L, true)
                || MealRoutine.orderActive(false, 1L, true))
            throw new AssertionError("food order timeout or missing recipient");

        if (MealRoutine.searchPlan(false, 0) != Plan.GO_AROUND
                || MealRoutine.searchPlan(false, 1) != Plan.GO_AROUND
                || MealRoutine.searchPlan(false, 2) != Plan.FROM_GIVE
                || MealRoutine.searchPlan(true, 2) != Plan.HUNT)
            throw new AssertionError("food order search radius and return");

        if (BagRequests.unloadFor(false, true, false) || !BagRequests.unloadFor(false, true, true)
                || !BagRequests.unloadFor(true, true, false) || !BagRequests.unloadFor(false, false, false))
            throw new AssertionError("unload for food, ordinary pickups and gifts");

        MealRoutine.PickupRetry retry = new MealRoutine.PickupRetry();
        java.util.UUID first = new java.util.UUID(0, 1);
        java.util.UUID other = new java.util.UUID(0, 2);
        if (retry.failed(first, 15) || retry.failed(first, 214) || !retry.failed(first, 215)
                || retry.allowed(first, 1414) || !retry.allowed(other, 215))
            throw new AssertionError("skip the blocked item only");
        retry.begin(300);
        if (retry.allowed(first, 300) || !retry.allowed(first, 1415)
                || retry.failed(other, 300) || retry.failed(first, 1415))
            throw new AssertionError("retry cooldown and changing targets");
        if (MealRoutine.finishShowing(20, false) || !MealRoutine.finishShowing(21, false)
                || MealRoutine.finishShowing(80, true) || !MealRoutine.finishShowing(81, true))
            throw new AssertionError("show before returning a gift");
        if (FoodSearch.nearestPlayer(Arrays.asList(1, 64, 65), true, p -> p != 1, p -> p * p) != 64
                || FoodSearch.nearestPlayer(Arrays.asList(65, 66), true, p -> true, p -> p * p) != null
                || FoodSearch.nearestPlayer(Arrays.asList(66, 65), false, p -> true, p -> p * p) != 65)
            throw new AssertionError("nearby food request radius");

        PenGrid grid = new PenGrid();
        if (!grid.enclosed(FoodSearch.Cell.FENCE, 0) || !grid.enclosed(FoodSearch.Cell.UNKNOWN, 0)
                || grid.enclosed(FoodSearch.Cell.BLOCKED, 0) || grid.enclosed(FoodSearch.Cell.OPEN, 0))
            throw new AssertionError("fenced pen, unloaded edge, cave or open field");

        System.out.println("CI_FOOD_OK");
    }
}
