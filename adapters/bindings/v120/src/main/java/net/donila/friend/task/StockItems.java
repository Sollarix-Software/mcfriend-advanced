package net.donila.friend.task;

import net.minecraft.world.item.ItemStack;

final class StockItems {
    private StockItems() {}

    static boolean grass(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.GRASS);
    }

    static boolean tool(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.DiggerItem;
    }

    static boolean sword(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.SwordItem;
    }
}
