package net.donila.friend.wood;

import java.util.function.IntFunction;
import java.util.function.ToIntFunction;
import net.donila.friend.skills.OpenSkills;

public abstract class AxeChoice {
    static int grade(Object material, Object wood, Object stone, Object gold, Object iron, Object diamond) {
        if (material == wood) return 1;
        if (material == stone || material == gold) return 2;
        if (material == iron) return 3;
        return material == diamond ? 4 : 5;
    }

    public static int can() { return OpenSkills.tool(); }

    static boolean allowed(int tier) { return tier > 0 && tier <= can(); }

    static int score(boolean gold, double speed) {
        int fast = (int)Math.min(499L, Math.round(speed * 10.0));
        return (gold ? 1 : 500) + fast;
    }

    static <I> I choose(I hand, I empty, int size, IntFunction<I> item, ToIntFunction<I> tier, ToIntFunction<I> rank) {
        I best = allowed(tier.applyAsInt(hand)) ? hand : empty;
        for (int i = 0; i < size; i++) {
            I next = item.apply(i);
            if (allowed(tier.applyAsInt(next)) && rank.applyAsInt(next) > rank.applyAsInt(best)) best = next;
        }
        return best;
    }

    static <I> int highest(I hand, int size, IntFunction<I> item, ToIntFunction<I> tier) {
        int highest = tier.applyAsInt(hand);
        if (!allowed(highest)) highest = 0;
        for (int i = 0; i < size; i++) {
            int next = tier.applyAsInt(item.apply(i));
            if (allowed(next)) highest = Math.max(highest, next);
        }
        return highest;
    }

    public static int howMany(int tier, int choice) {
        if (tier < 4) {
            return tier >= 2 ? 32 : 16;
        }

        boolean may = choice == 16 || choice == 32 || choice == 64 || tier >= 5 && choice == 128;
        return may ? choice : 32;
    }
}
