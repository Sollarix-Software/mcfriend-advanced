package net.donila.friend.item;
import net.donila.friend.skills.MineProgress;

public abstract class PickaxeRules {
    static final String MARK = "mcfriend_kirka_hozyaiki";
    public static final int BLOCK = 40;
    public static final int CRACKLE = 5;

    static boolean hidden(boolean marked) {
        return marked && !MineProgress.take("к1");
    }

    static int initialDamage(int maximum) {
        return Math.max(0, maximum - BLOCK);
    }

    static double efficiency(int level) {
        return level > 0 ? level * level + 1.0 : 0.0;
    }
}
