package net.donila.friend.task;

import java.util.Arrays;
import net.donila.friend.task.PastimeRules.Game;
import net.donila.friend.task.PastimeRules.Team;

public final class PastimeAcceptance {
    public static void main(String[] args) {
        if (Game.values().length != 7 || Game.STARE.capacity != 2 || !Game.FISH.teams() || !Game.SNOW.teams())
            throw new AssertionError("game modes");
        if (PastimeRules.level(2, 1000) != 0 || PastimeRules.level(3, 0) != 1)
            throw new AssertionError("lessons precede catches");
        for (int level = 2; level <= PastimeRules.SKILLS.length; level++) {
            int required = PastimeRules.requirement(level);
            if (PastimeRules.level(3, required - 1) != level - 1 || PastimeRules.level(3, required) != level)
                throw new AssertionError("fishing tier " + level);
        }
        if (PastimeRules.waitTicks(200, 300, true, 9) != 45
                || PastimeRules.waitTicks(500, 0, false, 1) != 600)
            throw new AssertionError("bounded fishing delay");
        if (PastimeRules.points("cod") != 1 || PastimeRules.points("salmon") != 2
                || PastimeRules.points("pufferfish") != 3 || PastimeRules.points("tropical_fish") != 3
                || PastimeRules.points("enchanted_book") != 5 || PastimeRules.points("enchanted_rod") != 5
                || PastimeRules.points("fishing_rod") != 0 || PastimeRules.points("unknown") != 0)
            throw new AssertionError("fish, treasure and junk");
        if (!PastimeRules.valid(Team.PAIRS, 2, 2, 2) || PastimeRules.valid(Team.PAIRS, 2, 1, 1)
                || PastimeRules.valid(Team.PAIRS, 3, 2, 2) || !PastimeRules.valid(Team.SPECIES, 2, 2, 0)
                || !PastimeRules.valid(Team.SOLO, 1, 1, 0) || PastimeRules.valid(Team.SOLO, 2, 0, 0))
            throw new AssertionError("two personal companions and their owners");
        int[] scores = {1, 5, 3, 3};
        int[] pairs = PastimeRules.totals(scores, new int[]{0, 0, 2, 2});
        int[] species = PastimeRules.totals(scores, new int[]{0, 1, 0, 1});
        if (!Arrays.equals(pairs, new int[]{6, 6, 6, 6}) || PastimeRules.best(pairs) != 6
                || !Arrays.equals(species, new int[]{4, 8, 4, 8}) || PastimeRules.best(species) != 8)
            throw new AssertionError("paired tie and companion team win");
        int[] sequence = {2, 0, 1};
        if (PastimeRules.sequenceLength(0) != 3 || PastimeRules.sequenceLength(4) != 7
                || !PastimeRules.correct(sequence, 0, 2) || PastimeRules.correct(sequence, 0, 0)
                || PastimeRules.correct(sequence, 3, 1) || PastimeRules.correct(sequence, 2, -1))
            throw new AssertionError("echo input and bounds");
        System.out.println("CI_PASTIMES_OK");
    }
}
