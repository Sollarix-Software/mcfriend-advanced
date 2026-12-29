package net.donila.friend.task;

import net.donila.friend.food.Food;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.tags.ItemTags;

/** Storage orders and item filters must agree on modded tools. */
public final class StockTools {
    private StockTools() {}

    static boolean food(ItemStack stack) { return Food.hasProperties(stack); }

    static boolean grass(ItemStack stack) { return StockItems.grass(stack); }

    /** Datapack swords and untagged SwordItem subclasses must fit the same bag and storage filters. */
    public static boolean sword(ItemStack stack) {
        return stack.is(ItemTags.SWORDS) || stack.getItem() instanceof SwordItem;
    }

    public static boolean tool(ItemStack stack) {
        return stack.getItem() instanceof ShearsItem || StockItems.tool(stack) || sword(stack);
    }
}
