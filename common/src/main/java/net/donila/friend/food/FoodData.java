package net.donila.friend.food;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class FoodData {
    private FoodData() {}

    static boolean edible(ItemStack stack) {
        return !stack.isEmpty() && !brew(stack) && stack.has(DataComponents.FOOD);
    }

    static boolean brew(ItemStack stack) {
        return stack.is(Items.POTION)
            || stack.is(Items.SPLASH_POTION)
            || stack.is(Items.LINGERING_POTION)
            || stack.is(Items.OMINOUS_BOTTLE);
    }

    static double restores(ItemStack stack) {
        FoodProperties food = (FoodProperties)stack.get(DataComponents.FOOD);
        return food == null ? 0.0 : food.nutrition() / 2.0;
    }

    static int chewTicks(ItemStack stack) {
        FoodProperties food = (FoodProperties)stack.get(DataComponents.FOOD);
        return food == null ? 0 : Math.max(1, Math.round(food.eatSeconds() * 20.0F));
    }
}
