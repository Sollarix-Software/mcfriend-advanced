package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

final class Meal {
    private Meal() {}

    static void remainder(BoryaEntity who, ItemStack portion) {
        if (portion.getItem().hasCraftingRemainingItem()) {
            HouseholdChests.placedThing(who, new ItemStack(portion.getItem().getCraftingRemainingItem()));
        }
    }

    static void finish(BoryaEntity who, ServerLevel world3, ItemStack s) {
        who.eat(world3, s.copyWithCount(1));
    }
}
