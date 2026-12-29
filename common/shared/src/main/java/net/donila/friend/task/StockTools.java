package net.donila.friend.task;

import net.donila.friend.food.Food;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;

/** Storage orders and item filters must agree on modded tools. */
public final class StockTools {
    private StockTools() {}

    static boolean food(ItemStack stack) { return Food.hasProperties(stack); }

    static boolean grass(ItemStack stack) { return StockItems.grass(stack); }

    public static boolean tool(ItemStack stack) {
        return stack.getItem() instanceof ShearsItem || StockItems.tool(stack) || StockItems.sword(stack);
    }
}
