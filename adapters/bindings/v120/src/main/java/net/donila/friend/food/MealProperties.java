package net.donila.friend.food;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

final class MealProperties {
    private MealProperties() {}

    static FoodProperties get(ItemStack stack) {
        return stack.getItem().getFoodProperties();
    }

    static boolean specialBottle(ItemStack stack) { return false; }
    static int nutrition(FoodProperties food) { return food.getNutrition(); }
    static int ticks(ItemStack stack, FoodProperties food) {
        return (food.isFastFood() ? 16 : 32);
    }
}
