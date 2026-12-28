package net.donila.friend.task;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;

final class PlankRecipe {
    private PlankRecipe() {}

    static ItemStack plankFrom(ServerLevel world3, ItemStack log) {
        CraftingInput entrance = CraftingInput.of(1, 1, List.of(log.copyWithCount(1)));
        return world3.getRecipeManager()
            .getRecipeFor(RecipeType.CRAFTING, entrance, world3)
            .map(r2 -> ((CraftingRecipe)r2.value()).assemble(entrance, world3.registryAccess()))
            .filter(WoodenThings::plank)
            .orElse(ItemStack.EMPTY);
    }
}
