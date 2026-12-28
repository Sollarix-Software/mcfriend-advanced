package net.donila.friend.task;

import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;

final class PlankRecipe {
    private PlankRecipe() {}

    static ItemStack plankFrom(ServerLevel world3, ItemStack log) {
        // 1.20.1: CraftingInput нет — берём временный верстачный контейнер 1 на 1. Клетки кладём
        // готовым списком: setItem у него дёргает menu.slotsChanged, а menu здесь null (меню нет).
        NonNullList<ItemStack> cell2 = NonNullList.withSize(1, ItemStack.EMPTY);
        cell2.set(0, log.copyWithCount(1));
        CraftingContainer entrance = new TransientCraftingContainer(null, 1, 1, cell2);
        return world3.getRecipeManager()
            .getRecipeFor(RecipeType.CRAFTING, entrance, world3)
            .map(r2 -> r2.assemble(entrance, world3.registryAccess()))
            .filter(WoodenThings::plank)
            .orElse(ItemStack.EMPTY);
    }
}
