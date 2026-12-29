package net.donila.friend.task;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.SingleRecipeInput;

final class RecipeInputs {
    private RecipeInputs() {}

    static String id(RecipeHolder<?> recipe) { return recipe.id().toString(); }
    static Recipe<?> value(RecipeHolder<?> recipe) { return recipe.value(); }

    static List<ItemStack> remainders(SmeltingRecipe recipe, SingleRecipeInput input) {
        return recipe.getRemainingItems(input);
    }

    static ItemStack smelt(SmeltingRecipe recipe, SingleRecipeInput input, ServerLevel level) {
        return recipe.assemble(input, level.registryAccess());
    }

    static SingleRecipeInput furnace(ItemStack stack) {
        return new SingleRecipeInput(stack);
    }

    static CraftingInput grid(int width, int height, List<ItemStack> inputs) {
        return CraftingInput.of(width, height, inputs);
    }

    static ItemStack assemble(RecipeHolder<?> recipe, CraftingInput input, ServerLevel level) {
        return assemble((CraftingRecipe)recipe.value(), input, level);
    }

    static ItemStack assemble(CraftingRecipe recipe, CraftingInput input, ServerLevel level) {
        return recipe.assemble(input, level.registryAccess());
    }
}
