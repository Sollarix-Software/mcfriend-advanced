package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

final class Meal {
    private Meal() {}

    static ItemStack remainder(ItemStack portion) {
        return portion.getItem().hasCraftingRemainingItem()
            ? new ItemStack(portion.getItem().getCraftingRemainingItem()) : ItemStack.EMPTY;
    }

    static void finish(BoryaEntity who, ServerLevel world3, ItemStack s) {
        who.eat(world3, s);
    }
}
