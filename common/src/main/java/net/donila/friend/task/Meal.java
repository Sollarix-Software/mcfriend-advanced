package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

final class Meal {
    private Meal() {}

    static void remainder(BoryaEntity who, ItemStack portion) {
        var properties = portion.get(net.minecraft.core.component.DataComponents.FOOD);
        if (properties != null) properties.usingConvertsTo().ifPresent(stack -> HouseholdChests.placedThing(who, stack));
    }

    static void finish(BoryaEntity who, ServerLevel world3, ItemStack s) {
        who.eat(world3, s.copyWithCount(1), (FoodProperties)s.get(DataComponents.FOOD));
    }
}
