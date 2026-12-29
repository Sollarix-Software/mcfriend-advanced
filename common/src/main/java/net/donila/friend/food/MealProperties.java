package net.donila.friend.food;

import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

final class MealProperties {
    private MealProperties() {}

    static FoodProperties get(ItemStack stack) {
        return (FoodProperties)stack.get(DataComponents.FOOD);
    }

    static boolean specialBottle(ItemStack stack) { return stack.is(Items.OMINOUS_BOTTLE); }
    static int nutrition(FoodProperties food) { return food.nutrition(); }
    static int ticks(ItemStack stack, FoodProperties food) {
        return Math.round(food.eatSeconds() * 20.0F);
    }
}
