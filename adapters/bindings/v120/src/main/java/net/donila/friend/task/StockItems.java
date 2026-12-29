package net.donila.friend.task;

import net.minecraft.world.item.ItemStack;

final class StockItems {
    private StockItems() {}

    static boolean grass(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.GRASS);
    }

    static boolean nativeTool(ItemStack stack) {
        return stack.getItem() instanceof net.minecraft.world.item.DiggerItem || stack.getItem() instanceof net.minecraft.world.item.SwordItem;
    }
}
