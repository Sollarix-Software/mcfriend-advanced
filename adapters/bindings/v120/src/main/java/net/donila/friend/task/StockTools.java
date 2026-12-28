package net.donila.friend.task;

import net.minecraft.world.item.ItemStack;

final class StockTools {
    static boolean food(ItemStack stack) {
        return stack.getItem().getFoodProperties() != null;
    }

    static boolean grass(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.GRASS);
    }

    static boolean tool(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.DiggerItem || stack.getItem() instanceof net.minecraft.world.item.SwordItem || stack.is(net.minecraft.world.item.Items.SHEARS);
    }
}
