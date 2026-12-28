package net.donila.friend.task;

import java.util.Collections;
import java.util.List;
import java.util.UUID;
import net.donila.friend.home.HomeEvents;
import net.donila.friend.home.HomeHistory;
import net.donila.friend.platform.CompanionTag;

/** Checks the same household policies and persisted state on each supported game version. */
public final class HouseholdAcceptance {
    private HouseholdAcceptance() {}

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void repair() {
        HomeRepair repair = new HomeRepair();
        CompanionTag saved = new CompanionTag();
        saved.putUuid("Who", new UUID(6, 9));
        saved.putBoolean("Paused", true);
        saved.putInt("Spent", 7);
        saved.putLong("ReviewUntil", 250L);
        saved.putIntArray("Bounds", new int[]{-3, 5, 1, 2, 8, 4});
        repair.readProgress(saved);
        CompanionTag copy = new CompanionTag();
        repair.writeProgress(copy);
        check(saved.uuid("Who").equals(copy.uuid("Who")) && copy.getBoolean("Paused")
                && copy.getLong("ReviewUntil") == 250L && repair.spent() == 7, "preserve paused repair");
        check(java.util.Arrays.equals(saved.getIntArray("Bounds"), repair.bounds()), "repair site bounds");
        repair.checkProgress();
        check(!repair.paused && !repair.accepted && repair.reviewUntil == 0L, "empty repair must not resume");
    }

    private static void homes() {
        check(!HomeHistory.built(19, 20) && !HomeHistory.built(20, 41)
                && HomeHistory.built(20, 40), "building requires 20 fresh blocks and half the area");
        CompanionTag save = new CompanionTag();
        CompanionTag history = new CompanionTag();
        CompanionTag place = new CompanionTag();
        place.putDouble("x", -1.5);
        place.putDouble("z", 8.5);
        history.putChildren("объявлено", Collections.singletonList(place));
        history.putLong("последнее", 400L);
        save.put("СобытияДома", history);
        HomeEvents events = new HomeEvents();
        events.load(save.value(), 150L);
        CompanionTag copy = new CompanionTag();
        events.save(copy.value());
        CompanionTag restored = copy.child("СобытияДома");
        List<CompanionTag> sites = restored.children("места");
        check(sites.size() == 1 && sites.get(0).getDouble("x") == -1.5 && sites.get(0).getDouble("z") == 8.5,
                "legacy announcement converted to home history");
        check(restored.getLong("последнее") == 150L, "clamp future home timestamp");
        events.load(copy.value(), 200L);
        events.save(copy.value());
        check(copy.child("СобытияДома").children("места").size() == 1, "no duplicate after reload");
    }

    private static void gifts() {
        check(!GiftReaction.ready(111, 100, false) && GiftReaction.ready(112, 100, false)
                && GiftReaction.ready(100, 100, true), "gift inspection waits for gaze or twelve ticks");
        check(ToolGifts.rank(0, 3, 0, 0) == Tools.Result.THANKS
                && ToolGifts.rank(1, 3, 3, 0) == Tools.Result.STOCK
                && ToolGifts.rank(2, 5, 4, 2) == Tools.Result.BEST_IN_DOES
                && ToolGifts.rank(2, 4, 4, 2) == Tools.Result.BEST_STOCK
                && ToolGifts.rank(2, 2, 4, 2) == Tools.Result.THIRD, "equal tools do not displace a better or equal spare");
    }

    private static void work() {
        check(SmeltingRoutine.toSmelt(8, 3, 2, 10) == 3 && SmeltingRoutine.toSmelt(8, 1, 1, 2) == 2
                && SmeltingRoutine.toSmelt(2, 3, 0, 4) == 0, "avoid duplicate smelting and respect available ore");
        check(FurnaceLedger.recoverable(3, 7, 5, true, false, false) == 3
                && FurnaceLedger.recoverable(3, 7, 5, false, true, false) == 5
                && FurnaceLedger.recoverable(0, 0, 5, false, false, true) == 1
                && FurnaceLedger.recoverable(0, 0, 5, false, false, false) == 0, "recover only own furnace contents");
        TowardTheChest route = new TowardTheChest(8);
        route.anew(30);
        check(!route.notLeftPlace(1230) && route.notLeftPlace(1231), "chest travel deadline");
        route.anew(1231);
        check(!route.notLeftPlace(1232), "fresh chest route resets deadline");
    }

    private static void unload() {
        check(StockReserve.portions(0, 3, 10) == 4 && StockReserve.portions(9, 3, 8) == 1
                && StockReserve.portions(10, 4, 9) == 0 && StockReserve.portions(0, 1, 2) == 2, "meal reserve cap");
        int[] counts = {0, 61, 58, 0};
        new StockReserve.Destination() {
            int remaining = 7;
            int size() { return counts.length; }
            int remaining() { return remaining; }
            boolean empty(int i) { return counts[i] == 0; }
            boolean valid(int i) { return i != 0; }
            boolean compatible(int i) { return i == 1; }
            int room(int i) { return 64 - counts[i]; }
            void store(int i, int count, boolean vacant) { counts[i] += count; remaining -= count; }
        }.fill();
        check(java.util.Arrays.equals(counts, new int[]{0, 64, 58, 4}), "merge compatible stacks first and skip locked slots");
    }

    private static void route() {
        check(!ProductionPlan.unreachable(1210, 10, 2)
                && ProductionPlan.unreachable(1211, 10, 0)
                && ProductionPlan.unreachable(10, 10, 3), "station timeout and path failures");
    }

    public static void verify() {
        route();
        unload();
        check(ChoreRoutine.fuelPortion(13, false) == 8 && ChoreRoutine.fuelPortion(4, false) == 4
                && ChoreRoutine.fuelPortion(9, true) == 1 && ChoreRoutine.fuelPortion(0, true) == 0, "safe household fuel portion");
        gifts();
        work();
        java.util.Map<String, Integer> missing = new java.util.LinkedHashMap<>();
        missing.put("already carried", -1);
        missing.put("wall", 12);
        missing.put("floor", 20);
        check(RepairRoutine.collect(missing, (item, amount) -> {
            check(!item.equals("already carried"), "ignore supplies already in bag");
            if (item.equals("wall")) return 5;
            check(amount == 11, "remaining budget reflects actual receipt");
            return amount;
        }) == 16, "bounded repair withdrawal");
        repair();
        homes();
        check(BuildingRoutine.gapLimit(false, false) == 2 && BuildingRoutine.gapLimit(false, true) == 4
                && BuildingRoutine.gapLimit(true, false) == 8, "construction tiers");
        check(StockOrder.limit("stock_food") == 8 && StockOrder.limit("stock_tool") == 1
                && StockOrder.limit("stock_blocks") == 64 && StockOrder.limit("stock_deposit") == 0, "storage quotas");
        check(OreIntoChest.better(0, 4096, 1, 2) && !OreIntoChest.better(0, 4097, 1, 2)
                && !OreIntoChest.better(1, 10, 1, 10), "ore grouping, range and tie");
        check(SupplySharing.giftSize(1) == 0 && SupplySharing.giftSize(3) == 1
                && SupplySharing.giftSize(10) == 2, "gift reserves");
        check(SupplySharing.needsFood(8, 20) && !SupplySharing.needsFood(9, 20)
                && SupplySharing.needsFood(19, 8) && !SupplySharing.needsFood(20, 8), "need for food");
        check(SupplySharing.needsLight(2, true, false) && !SupplySharing.needsLight(2, false, false)
                && !SupplySharing.needsLight(3, false, true), "need for light");
        check(ChoreRoutine.accepted(4, 2, 3) == 1 && ChoreRoutine.accepted(4, 2, 1) == 0
                && ChoreRoutine.accepted(4, 2, 10) == 4, "only debit accepted fuel");
    }
}
