package net.donila.friend.task;

import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** Native recipe display, ingredient and furnace APIs. */
final class PlanningRecipes {
    private final Map<Item, Integer> fuels = AbstractFurnaceBlockEntity.getFuel();

    PlanningRecipes(BlockPos origin) {}

    static ItemStack preview(Recipe<?> recipe, ServerLevel level) {
        return recipe.getResultItem(level.registryAccess());
    }

    static List<Ingredient> ingredients(Recipe<?> recipe) { return recipe.getIngredients(); }
    static boolean blank(Ingredient ingredient) { return ingredient.isEmpty(); }
    static Iterable<ItemStack> candidates(Ingredient ingredient) {
        return java.util.Arrays.asList(ingredient.getItems());
    }

    static int cookingTime(SmeltingRecipe furnace) { return furnace.getCookingTime(); }
    int duration(ServerLevel level, ItemStack stack) { return fuels.getOrDefault(stack.getItem(), 0); }

    static ItemStack fuelRemainder(ItemStack unit) {
        Item remainder = unit.getItem().getCraftingRemainingItem();
        return remainder == null ? null : new ItemStack(remainder);
    }
}
