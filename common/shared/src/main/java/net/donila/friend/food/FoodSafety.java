package net.donila.friend.food;

import java.util.function.Function;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;

public final class FoodSafety {
    private FoodSafety() {}

    public static boolean poisons(ItemStack stack) {
        return FoodEffects.poisons(stack);
    }

    static <E> boolean unsafe(Iterable<E> possible, Function<E, MobEffect> effect) {
        for (E entry : possible) {
            if (!effect.apply(entry).isBeneficial()) return true;
        }
        return false;
    }
}
