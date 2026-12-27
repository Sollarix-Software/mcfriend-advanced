package net.donila.friend.task;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.screen.ScreenHandler;

/** CraftingInventory calls its handler even when filling a detached recipe preview. */
final class RecipeGrid extends ScreenHandler {
    private RecipeGrid() {
        super(null, -1);
    }

    static CraftingInventory square(int side) {
        return rectangle(side, side);
    }

    static CraftingInventory rectangle(int width, int height) {
        return new CraftingInventory(new RecipeGrid(), width, height);
    }

    @Override public boolean canUse(PlayerEntity player) {
        return false;
    }
}
