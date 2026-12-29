package net.donila.friend.task;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import java.util.stream.Stream;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.SingleRecipeInput;

final class RecipeInputs {
    private RecipeInputs() {}

    static Stream<OrderPlanner.Entry> entries(RecipeManager manager) {
        return manager.getRecipes().stream()
            .map(holder -> new OrderPlanner.Entry(holder.id().toString(), holder.value()));
    }

    static SingleRecipeInput furnace(ItemStack stack) {
        return new SingleRecipeInput(stack);
    }

    static CraftingInput grid(int width, int height, List<ItemStack> inputs) {
        return CraftingInput.of(width, height, inputs);
    }

    static ItemStack assemble(RecipeHolder<?> recipe, CraftingInput input, ServerLevel level) {
        return ((CraftingRecipe)recipe.value()).assemble(input, level.registryAccess());
    }
}
