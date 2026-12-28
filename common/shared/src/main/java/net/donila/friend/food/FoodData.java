package net.donila.friend.food;

import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class FoodData {
    private FoodData() {}

    static boolean edible(ItemStack stack) {
        return !stack.isEmpty() && !brew(stack) && MealProperties.get(stack) != null;
    }

    static boolean brew(ItemStack stack) {
        return stack.is(Items.POTION)
            || stack.is(Items.SPLASH_POTION)
            || stack.is(Items.LINGERING_POTION)
            || MealProperties.specialBottle(stack);
    }

    static double restores(ItemStack stack) {
        FoodProperties food = MealProperties.get(stack);
        return food == null ? 0.0 : MealProperties.nutrition(food) / 2.0;
    }

    static int chewTicks(ItemStack stack) {
        FoodProperties food = MealProperties.get(stack);
        return food == null ? 0 : Math.max(1, MealProperties.ticks(stack, food));
    }
}
