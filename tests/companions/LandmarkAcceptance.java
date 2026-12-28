package net.donila.friend.task;

import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.task.LandmarkScan.Marker;

public final class LandmarkAcceptance {
    private LandmarkAcceptance() {}

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void verify() {
        int[] cursor = new int[1];
        LandmarkView<Integer> view = LandmarkScan.inspect((x, y, z) -> {
            check(x * x + y * y + z * z <= 100, "probe outside the scan sphere");
            cursor[0] = x;
            if (y != 0 || z != 0) return null;
            if (x == -10 || x == 1) return Marker.SPAWNER;
            return x == 2 ? Marker.RAIL : null;
        }, () -> cursor[0], Comparator.comparingInt(x -> Math.abs(x)));
        check(view.spawner().equals(Arrays.asList(1, -10)), "spawners must survive classification and sort by distance");
        check(view.rails().equals(Collections.singletonList(2)) && view.spider().isEmpty(), "landmarks use separate lists");
        check("slime".equals(LandmarkScan.warning(true, false, false, false, "slime", "breeze", "warden")), "slime sighting");
        check(LandmarkScan.warning(true, true, false, false, "slime", "breeze", "warden") == null, "magma cube is not a slime sighting");
        check("warden".equals(LandmarkScan.warning(false, false, false, true, "slime", "breeze", "warden")), "warden sighting");

        CompanionTag cell = new CompanionTag();
        cell.putString("B", "minecraft:stone");
        check("minecraft:stone".equals(RepairRoutine.savedState(cell).getString("Name")), "legacy home snapshot");
        CompanionTag state = new CompanionTag();
        state.putString("Name", "minecraft:oak_slab");
        cell.put("S", state);
        check("minecraft:oak_slab".equals(RepairRoutine.savedState(cell).getString("Name")), "full block state takes priority");
        check(!RepairRoutine.singleItem("type", () -> "double"), "do not rebuild double slabs with one item");
        check(StationWork.inOutdoorBand(2) && StationWork.inOutdoorBand(6) && !StationWork.inOutdoorBand(6.1), "placement range");
        check(!MealSelection.huntable(true, true, false, false, true), "do not hunt leashed animals");
        boolean[] forgotten = new boolean[1];
        String picked = FurnaceWork.choose(null, "old", p -> true, p -> false, p -> true,
            () -> forgotten[0] = true, () -> "near");
        check(forgotten[0] && "near".equals(picked), "missing furnace in a loaded chunk");
        forgotten[0] = false;
        FurnaceWork.choose(null, "old", p -> false, p -> false, p -> true,
            () -> forgotten[0] = true, () -> null);
        check(!forgotten[0], "keep furnace memory in unloaded chunks");
    }
}
