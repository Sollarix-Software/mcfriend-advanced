package net.donila.friend.entity;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CompanionBodyAcceptance {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void verify() {
        check(CompanionBody.boatHead(-179, 179, 20) == 181, "shortest arc at ±180");
        check(CompanionBody.boatHead(90, 0, 30) == 30, "boat head limit");
        check(CompanionBody.crossesRain(0, 0, 0, 1, 2, -1,
                (x, y, z) -> x == .5 && y == 1 && z == -.5), "intermediate rain cell");
        double[] motion = {1, .2, 1};
        double[] step = CompanionBody.movement(motion, true, 1, .2, 1, () -> true,
                (x, y, z) -> x != 0, (x, z) -> check(!x && z, "slide velocity"), (x, y, z) -> new double[]{x,y,z});
        check(step[0] == 0 && step[1] == .2 && step[2] == 1, "slide along dry edge");
        check(CompanionBody.movement(motion, false, 1, .2, 1, () -> true,
                (x, y, z) -> true, (x, z) -> {}, (x, y, z) -> null) == motion, "external movement");
        int[] changed = {0};
        CompanionBody.hunt(0, .019F, v -> changed[0]++);
        CompanionBody.hunt(0, .02F, v -> changed[0]++);
        check(changed[0] == 1, "hunt tracking threshold");
        CompanionVitality.syncPenalty(true, true, () -> changed[0]++, () -> changed[0]--);
        CompanionVitality.syncPenalty(false, true, () -> changed[0]++, () -> changed[0]--);
        check(changed[0] == 0, "remove shield penalty once");
        check(CompanionVitality.weaken(20, true, false, false, 20, ticks -> ticks) == 8, "negative effect");
        check(CompanionVitality.weaken(20, true, false, true, 20, ticks -> ticks) == 20, "infinite effect");
        check(CompanionVitality.weaken(20, false, false, false, 20, ticks -> ticks) == 20, "positive effect");
        check(CompanionVitality.potionLine("wither", () -> true, 1, 2, 3, 4, 5, 6) == 3, "poison response");

        Map<Integer, String> placed = new LinkedHashMap<>();
        for (int i = 0; i <= 64; i++) CompanionInteraction.remember(placed, i, "minecraft:overworld", "oak");
        check(placed.size() == 64 && !placed.containsKey(0), "oldest block evicted");
        String expected = placed.get(1);
        check("minecraft:overworld|oak".equals(expected), "saved block format");
        check(CompanionInteraction.owns(expected, () -> true, () -> "minecraft:overworld", () -> "oak"), "known block");
        check(!CompanionInteraction.owns(expected, () -> true, () -> "minecraft:the_end", () -> "oak"), "other world");
        check(!CompanionInteraction.owns(expected, () -> false, () -> "", () -> { throw new AssertionError(); }), "unloaded chunk");
        check(!CompanionInteraction.owns(null, () -> true, () -> "minecraft:overworld", () -> "oak"), "legacy unknown");
    }
}
