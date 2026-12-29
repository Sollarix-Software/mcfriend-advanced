package net.donila.friend.task;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.CraftingRecipe;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.SimpleContainer;

final class RecipeInputs {
    private RecipeInputs() {}

    static String id(Recipe<?> recipe) { return recipe.getId().toString(); }
    static Recipe<?> value(Recipe<?> recipe) { return recipe; }

    static List<ItemStack> remainders(SmeltingRecipe recipe, SimpleContainer input) {
        return recipe.getRemainingItems(input);
    }

    static ItemStack smelt(SmeltingRecipe recipe, SimpleContainer input, ServerLevel level) {
        return recipe.assemble(input, level.registryAccess());
    }

    static SimpleContainer furnace(ItemStack stack) {
        return new SimpleContainer(stack);
    }

    static TransientCraftingContainer grid(int width, int height, List<ItemStack> inputs) {
        // Fill before constructing the container. A null menu cannot receive slotsChanged.
        var cells = net.minecraft.core.NonNullList.withSize(inputs.size(), ItemStack.EMPTY);
        for (int i = 0; i < inputs.size(); i++) cells.set(i, inputs.get(i));
        return new TransientCraftingContainer(null, width, height, cells);
    }

    static ItemStack assemble(CraftingRecipe recipe, TransientCraftingContainer input, ServerLevel level) {
        return recipe.assemble(input, level.registryAccess());
    }
}
