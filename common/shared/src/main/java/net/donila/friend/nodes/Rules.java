package net.donila.friend.nodes;

import java.util.function.Predicate;
import net.donila.friend.food.Food;
import net.donila.friend.food.FoodSafety;
import net.donila.friend.task.StockTools;
import net.minecraft.world.item.ItemStack;

final class Rules extends ItemRules {
    private Rules() {}

    static Predicate<ItemStack> of(String name) {
        return select(name, StockTools::tool, Food::edible, FoodSafety::poisons, ItemStack::isEmpty);
    }
}
