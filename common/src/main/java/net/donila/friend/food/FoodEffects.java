package net.donila.friend.food;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

final class FoodEffects {
    private FoodEffects() {}

    static boolean poisons(ItemStack s) {
        FoodProperties food = (FoodProperties)s.get(DataComponents.FOOD);
        return food != null && FoodSafety.unsafe(food.effects(), what -> what.effect().getEffect().value());
    }
}
