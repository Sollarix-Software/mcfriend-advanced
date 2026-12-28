package net.donila.friend.task;

import net.minecraft.world.item.ItemStack;

final class StockTools {
    static boolean food(ItemStack stack) {
        return stack.has(net.minecraft.core.component.DataComponents.FOOD);
    }

    static boolean grass(ItemStack stack) {
        return stack.is(net.minecraft.world.item.Items.SHORT_GRASS);
    }

    static boolean tool(ItemStack stack) {
        return stack.has(net.minecraft.core.component.DataComponents.TOOL) || stack.is(net.minecraft.world.item.Items.SHEARS);
    }
}
