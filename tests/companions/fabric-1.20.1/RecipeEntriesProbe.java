package net.donila.friend.task;

import java.util.List;
import net.donila.friend.platform.ResourceIds;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmeltingRecipe;

public final class RecipeEntriesProbe {
    private RecipeEntriesProbe() {}

    public static void verify() {
        var manager = new RecipeManager();
        var first = recipe("a");
        var second = recipe("b");
        manager.replaceRecipes(List.of(second, first));
        var entries = RecipeAssembly.byOutput(OrderPlanner.entries(manager), entry -> true,
            OrderPlanner.Entry::id, entry -> Items.IRON_INGOT).get(Items.IRON_INGOT);
        if (!entries.equals(List.of(new OrderPlanner.Entry("custom:a", first),
                                     new OrderPlanner.Entry("custom:b", second)))) {
            throw new AssertionError("recipe ids, order or identity lost");
        }
        manager.replaceRecipes(List.of(first));
        if (!OrderPlanner.entries(manager).toList().equals(List.of(entries.get(0)))) {
            throw new AssertionError("removed recipe still visible");
        }
    }

    private static SmeltingRecipe recipe(String name) {
        return new SmeltingRecipe(ResourceIds.of("custom", name), "", CookingBookCategory.BLOCKS,
            Ingredient.of(Items.RAW_IRON), new ItemStack(Items.IRON_INGOT), 0.7F, 200);
    }
}
