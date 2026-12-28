package net.donila.friend.task;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

final class PlankRecipe {
    private PlankRecipe() {}

    static ItemStack plankFrom(ServerLevel world3, ItemStack log) {
        var entrance = RecipeInputs.grid(1, 1, java.util.List.of(log.copyWithCount(1)));
        return world3.getRecipeManager()
            .getRecipeFor(RecipeType.CRAFTING, entrance, world3)
            .map(r2 -> r2.assemble(entrance, world3.registryAccess()))
            .filter(WoodenThings::plank)
            .orElse(ItemStack.EMPTY);
    }
}
