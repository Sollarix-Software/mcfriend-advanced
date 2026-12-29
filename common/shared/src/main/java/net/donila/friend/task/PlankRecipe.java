package net.donila.friend.task;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

final class PlankRecipe {
    private PlankRecipe() {}

    static ItemStack craftSingle(ServerLevel world3, ItemStack input) {
        var entrance = RecipeInputs.grid(1, 1, java.util.List.of(input));
        return world3.getRecipeManager()
            .getRecipeFor(RecipeType.CRAFTING, entrance, world3)
            .map(recipe -> RecipeInputs.assemble(recipe, entrance, world3))
            .orElse(ItemStack.EMPTY);
    }
}
