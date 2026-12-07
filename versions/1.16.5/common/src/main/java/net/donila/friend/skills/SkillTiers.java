package net.donila.friend.skills;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class SkillTiers {
    public static final String[] ВЕТКИ = new String[]{"borya", "mine", "herd", "garden", "fight", "friend"};
    private static final Map<String, Integer> СТУПЕНЬ = new ConcurrentHashMap<String, Integer>();
    private static final Map<String, Integer> ПОКАЗАНО = new ConcurrentHashMap<String, Integer>();

    private SkillTiers() {
    }

    public static int ступень(String ветка) {
        if ("fight".equals(ветка)) {
            return FightProgress.ступень();
        }
        if ("mine".equals(ветка)) {
            return MineProgress.ступень();
        }
        if ("borya".equals(ветка)) {
            return Math.max(1, OpenSkills.инструменты());
        }
        if (BranchPoints.своя(ветка)) {
            return Math.max(1, Math.min(5, OpenSkills.открытыхВВетке(ветка)));
        }
        return СТУПЕНЬ.getOrDefault(ветка, 1);
    }

    public static int показано(String ветка) {
        if ("fight".equals(ветка)) {
            return Math.min(SkillTiers.ступень(ветка), FightProgress.показаннаяСтупень());
        }
        if ("mine".equals(ветка)) {
            return Math.min(SkillTiers.ступень(ветка), MineProgress.показаннаяСтупень());
        }
        if ("borya".equals(ветка)) {
            Integer п = WorldSkills.get().ступеньБориПоказана;
            return Math.min(SkillTiers.ступень(ветка), п == null ? 1 : п);
        }
        if (OpenSkills.САД.equals(ветка)) {
            Integer п = WorldSkills.get().ступеньСадаПоказана;
            return Math.max(1, Math.min(SkillTiers.ступень(ветка), п == null ? 1 : п));
        }
        if (OpenSkills.СТАДО.equals(ветка)) {
            Integer п = WorldSkills.get().ступеньСтадаПоказана;
            return Math.max(1, Math.min(SkillTiers.ступень(ветка), п == null ? 1 : п));
        }
        return Math.min(SkillTiers.ступень(ветка), ПОКАЗАНО.getOrDefault(ветка, SkillTiers.ступень(ветка)));
    }

    private static boolean своя(String ветка) {
        return "fight".equals(ветка) || "borya".equals(ветка) || "mine".equals(ветка) || BranchPoints.своя(ветка);
    }

    public static void поставить(String ветка, int n) {
        if (BranchPoints.своя(ветка)) {
            BranchPoints.поставитьСтупень(ветка, n);
            return;
        }
        if (SkillTiers.своя(ветка)) {
            return;
        }
        int ст = Math.max(1, Math.min(5, n));
        СТУПЕНЬ.put(ветка, ст);
        ПОКАЗАНО.put(ветка, ст);
    }

    public static synchronized boolean повысить(String ветка) {
        if (SkillTiers.своя(ветка)) {
            return false;
        }
        int ст = SkillTiers.ступень(ветка);
        if (ст >= 5) {
            return false;
        }
        ПОКАЗАНО.putIfAbsent(ветка, ст);
        СТУПЕНЬ.put(ветка, ст + 1);
        return true;
    }

    public static void показать(String ветка, int n) {
        int ст = Math.max(1, Math.min(SkillTiers.ступень(ветка), n));
        if ("fight".equals(ветка)) {
            FightProgress.показатьСтупень(ст);
            return;
        }
        if ("mine".equals(ветка)) {
            MineProgress.показатьСтупень(ст);
            return;
        }
        if ("borya".equals(ветка)) {
            WorldSkills п = WorldSkills.get();
            п.ступеньБориПоказана = ст;
            п.изменено();
            return;
        }
        if (OpenSkills.САД.equals(ветка)) {
            WorldSkills п = WorldSkills.get();
            п.ступеньСадаПоказана = Integer.valueOf(ст);
            п.изменено();
            return;
        }
        if (OpenSkills.СТАДО.equals(ветка)) {
            WorldSkills п = WorldSkills.get();
            п.ступеньСтадаПоказана = Integer.valueOf(ст);
            п.изменено();
            return;
        }
        ПОКАЗАНО.put(ветка, ст);
    }

    public static boolean есть(String ветка) {
        for (String в : ВЕТКИ) {
            if (в.equals(ветка)) {
                return true;
            }
        }
        return false;
    }
}
