package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

final class Meal {
    private Meal() {}

    // Bowls are already represented by the food/use remainder component.
    static boolean bowlFood(ItemStack portion) { return false; }

    static ItemStack remainder(ItemStack portion) {
        var properties = portion.get(DataComponents.FOOD);
        return properties == null ? ItemStack.EMPTY : properties.usingConvertsTo().orElse(ItemStack.EMPTY);
    }

    static void finish(BoryaEntity who, ServerLevel world3, ItemStack s) {
        who.eat(world3, s, (FoodProperties)s.get(DataComponents.FOOD));
    }
}
