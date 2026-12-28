package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.food.FoodProperties.PossibleEffect;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

final class Meal {
    private Meal() {}

    static boolean bad(ItemStack s) {
        FoodProperties food = (FoodProperties)s.get(DataComponents.FOOD);
        if (food != null && !s.is(Items.CHICKEN)) {
            for (PossibleEffect what : food.effects()) {
                if (!((MobEffect)what.effect().getEffect().value()).isBeneficial()) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    static void remainder(BoryaEntity who, ItemStack portion) {
        var properties = portion.get(net.minecraft.core.component.DataComponents.FOOD);
        if (properties != null) properties.usingConvertsTo().ifPresent(stack -> HouseholdChests.placedThing(who, stack));
    }

    static void finish(BoryaEntity who, ServerLevel world3, ItemStack s) {
        who.eat(world3, s.copyWithCount(1), (FoodProperties)s.get(DataComponents.FOOD));
    }
}
