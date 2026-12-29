package net.donila.friend.task;

import net.minecraft.world.item.ItemStack;

final class StockItems {
    private StockItems() {}

    static boolean grass(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.SHORT_GRASS);
    }

    static boolean tool(ItemStack stack) {
        return stack.has(net.minecraft.core.component.DataComponents.TOOL);
    }

    static boolean sword(ItemStack stack) {
        return stack.is(net.minecraft.tags.ItemTags.SWORDS);
    }
}
