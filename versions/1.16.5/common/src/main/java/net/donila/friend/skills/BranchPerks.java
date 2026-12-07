package net.donila.friend.skills;

import java.util.List;

/** Перки и порядок узлов веток «Садовничество» и «Животноводство». */
public final class BranchPerks {
    public static final String МОТЫГА_ДЕРЕВО = "wooden_hoe";
    public static final String МОТЫГА_КАМЕНЬ = "stone_hoe";
    public static final String МОТЫГА_ЖЕЛЕЗО = "iron_hoe";
    public static final String МОТЫГА_АЛМАЗ = "diamond_hoe";
    public static final String МОТЫГА_МАСТЕР = "diamond_hoe_glint";

    public static final String СЕМЕНА = "wheat_seeds";
    public static final String ПШЕНИЦА = "wheat";
    public static final String МОРКОВЬ = "carrot";
    public static final String ЗОЛОТАЯ_МОРКОВЬ = "golden_carrot";
    public static final String ЯБЛОКО = "enchanted_golden_apple";

    public static final List<String> УЗЛЫ_САДА = List.of(
        МОТЫГА_ДЕРЕВО, МОТЫГА_КАМЕНЬ, МОТЫГА_ЖЕЛЕЗО, МОТЫГА_АЛМАЗ, МОТЫГА_МАСТЕР
    );
    public static final List<String> УЗЛЫ_СТАДА = List.of(
        СЕМЕНА, ПШЕНИЦА, МОРКОВЬ, ЗОЛОТАЯ_МОРКОВЬ, ЯБЛОКО
    );

    private BranchPerks() {
    }

    public static boolean есть(String ветка, String id) {
        return OpenSkills.открыт(ветка, id);
    }

    public static List<String> порядок(String ветка) {
        if (OpenSkills.САД.equals(ветка)) {
            return УЗЛЫ_САДА;
        }
        if (OpenSkills.СТАДО.equals(ветка)) {
            return УЗЛЫ_СТАДА;
        }
        return List.of();
    }
}
