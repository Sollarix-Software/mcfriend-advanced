package net.donila.friend.task;

import java.util.Arrays;

/** Game and fishing progression rules, in server ticks. No game classes needed. */
public final class PastimeRules {
    private PastimeRules() {}

    public enum Game {
        HIDE("Прятки", 2600, 8), TAG("Догонялки", 2400, 8), SNOW("Снежки", 2400, 8),
        FISH("Рыболовный турнир", 3600, 8), HUNT("Поиск сокровища", 2400, 8),
        STARE("Гляделки", 800, 2), ECHO("Повтори за мной", 2400, 4);
        public final String title;
        public final int duration, capacity;

        Game(String title, int duration, int capacity) {
            this.title = title;
            this.duration = duration;
            this.capacity = capacity;
        }

        public boolean teams() { return this == SNOW || this == FISH; }
    }

    public enum Team { SOLO, SPECIES, PAIRS }

    public static boolean valid(Team mode, int people, int companions, int pairs) {
        if (mode == Team.SOLO) return people > 0 && companions > 0;
        if (mode == Team.SPECIES) return people >= 2 && companions >= 2;
        return pairs >= 2 && people == pairs && companions == pairs;
    }

    public static final String[] SKILLS = {"Ученик", "Терпение", "Реакция", "Хорошее место",
        "Рыбные места", "Самостоятельность", "Искатель сокровищ", "Кормилец", "Мастер рыбалки"};
    private static final int[] MILESTONES = {0, 2, 4, 6, 9, 12, 16, 20, 25};

    public static int level(int lessons, int catches) {
        if (lessons < 3) return 0;
        int tier = 1;
        while (tier < MILESTONES.length && catches >= MILESTONES[tier]) tier++;
        return tier;
    }

    public static int requirement(int tier) { return MILESTONES[tier - 1]; }

    /** Match the vanilla fishing loot groups. Unknown datapack junk cannot grant treasure points. */
    public static int points(String item) {
        switch (item) {
            case "cod": return 1;
            case "salmon": return 2;
            case "pufferfish": case "tropical_fish": return 3;
            case "bow": case "enchanted_book": case "name_tag": case "nautilus_shell":
            case "saddle": case "enchanted_rod": return 5;
            default: return 0;
        }
    }

    public static int waitTicks(int random, int lureTicks, boolean raining, int level) {
        int base = 100 + Math.min(Math.max(0, random), 500);
        int wait = Math.max(60, base - Math.max(lureTicks, 0) - (level >= 2 ? 30 : 0));
        return raining ? wait * 3 / 4 : wait;
    }

    public static int sequenceLength(int turn) { return Math.min(7, 3 + turn); }

    /** Return the index of the first matching point. Unknown blocks never score. */
    public static boolean correct(int[] sequence, int index, int point) {
        return index >= 0 && index < sequence.length && point >= 0 && sequence[index] == point;
    }

    /** Scores are aggregated per team. Include all joint winners, including ties. */
    public static int[] totals(int[] scores, int[] groups) {
        if (scores.length != groups.length) throw new IllegalArgumentException("Unpaired scores");
        int[] totals = new int[scores.length];
        for (int i = 0; i < scores.length; i++) {
            for (int j = 0; j < scores.length; j++) if (groups[i] == groups[j]) totals[i] += scores[j];
        }
        return totals;
    }

    public static int best(int[] scores) { return Arrays.stream(scores).max().orElse(0); }
}
