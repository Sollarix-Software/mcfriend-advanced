package net.donila.friend.skills;

/** Shared costs and XP carry-over. Mining level zero is locked until the first pickaxe. */
public enum SkillProgression {
    MINING(1, 1, 30, 40, 54, 72, 96, 128, 170, 226, 300),
    COMBAT(0, 6, 2, 3, 4, 5, 6, 8, 11, 15, 20, 27, 36, 47, 63, 84, 112);

    private final int first;
    private final int[] costs;

    SkillProgression(int first, int xpPerUnit, int... prices) {
        this.first = first;
        costs = prices;
        for (int i = 0; i < costs.length; i++) costs[i] *= xpPerUnit;
    }

    public int last() {
        return first + costs.length;
    }

    public int required(int level) {
        return level >= last() ? 0 : costs[Math.max(first, level) - first];
    }

    public Result advance(int level, int experience) {
        while (level >= first && level < last() && experience >= required(level)) {
            experience -= required(level);
            level++;
        }
        return new Result(level, level >= last() ? 0 : experience);
    }

    public static final class Result {
        public final int level;
        public final int experience;

        private Result(int level, int experience) {
            this.level = level;
            this.experience = experience;
        }
    }
}
