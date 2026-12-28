package net.donila.friend.skills;

public final class SkillProgressionAcceptance {
    public static void main(String[] args) {
        verify(SkillProgression.MINING, 1, 30, 40, 54, 72, 96, 128, 170, 226, 300);
        verify(SkillProgression.COMBAT, 0, 12, 18, 24, 30, 36, 48, 66, 90, 120, 162, 216, 282, 378, 504, 672);
        expect(SkillProgression.MINING.advance(0, 120), 0, 120);
        expect(SkillProgression.MINING.advance(1, 71), 3, 1);
        expect(SkillProgression.COMBAT.advance(0, 31), 2, 1);
        System.out.println("CI_SKILL_PROGRESSION_OK");
    }

    private static void verify(SkillProgression rules, int first, int... costs) {
        for (int i = 0; i < costs.length; i++) {
            int level = first + i;
            expect(rules.advance(level, costs[i] - 1), level, costs[i] - 1);
            expect(rules.advance(level, costs[i]), level + 1, 0);
        }
        expect(rules.advance(first, Integer.MAX_VALUE), first + costs.length, 0);
        if (rules.required(first + costs.length) != 0) throw new AssertionError("cost at cap");
    }

    private static void expect(SkillProgression.Result result, int level, int xp) {
        if (result.level != level || result.experience != xp) throw new AssertionError(level + "/" + xp);
    }
}
