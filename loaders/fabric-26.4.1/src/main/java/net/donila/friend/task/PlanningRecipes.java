package net.donila.friend.task;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;

/** Native recipe display, ingredient and furnace APIs. */
final class PlanningRecipes {
    private final FabricPortRecipes fuels;

    PlanningRecipes(BlockPos origin) { fuels = new FabricPortRecipes(origin); }

    static ItemStack preview(Recipe<?> recipe, ServerLevel level) {
        return FabricPortRecipes.preview(recipe);
    }

    static List<Ingredient> ingredients(Recipe<?> recipe) { return FabricPortRecipes.ingredients(recipe); }
    static boolean blank(Ingredient ingredient) { return ingredient == null; }
    static Iterable<ItemStack> candidates(Ingredient ingredient) {
        return ingredient.items().map(ItemStack::new).toList();
    }

    static int cookingTime(SmeltingRecipe furnace) { return furnace.cookingTime(); }
    int duration(ServerLevel level, ItemStack stack) { return fuels.duration(level, stack); }

    static ItemStack fuelRemainder(ItemStack unit) {
        var remainder = unit.getItem().getCraftingRemainder();
        return remainder == null ? null : remainder.create();
    }
}
