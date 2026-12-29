package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BowlFoodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SuspiciousStewItem;

final class Meal {
    private Meal() {}

    static boolean bowlFood(ItemStack portion) {
        return portion.getItem() instanceof BowlFoodItem || portion.getItem() instanceof SuspiciousStewItem;
    }

    static ItemStack remainder(ItemStack portion) {
        // Before food components, honey and modded foods expose a crafting remainder.
        return portion.getItem().hasCraftingRemainingItem()
            ? new ItemStack(portion.getItem().getCraftingRemainingItem()) : ItemStack.EMPTY;
    }

    static void finish(BoryaEntity who, ServerLevel world3, ItemStack s) {
        who.eat(world3, s);
    }
}
