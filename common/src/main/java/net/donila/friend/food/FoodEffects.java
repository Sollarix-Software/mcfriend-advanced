package net.donila.friend.food;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

final class FoodEffects {
    private FoodEffects() {}

    static boolean poisons(ItemStack s, FoodProperties food) {
        return FoodSafety.unsafe(food.effects(), what -> what.effect().getEffect().value());
    }
}
