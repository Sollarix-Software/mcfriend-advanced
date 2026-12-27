package net.donila.friend.task;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;

/** A detached furnace for vanilla's data-driven fuel lookup before a station is reserved. */
final class FabricPortRecipes extends FurnaceBlockEntity {
    FabricPortRecipes(BlockPos position) {
        super(position, Blocks.FURNACE.defaultBlockState());
    }

    int duration(ServerLevel level, ItemStack stack) {
        return getBurnDuration(level, stack);
    }

    static List<Ingredient> ingredients(Recipe<?> recipe) {
        // Keep holes in shaped patterns. The flat placement list omits them.
        if (recipe instanceof ShapedRecipe shaped) {
            return shaped.getIngredients().stream().map(slot -> slot.orElse(null)).toList();
        }
        return recipe.placementInfo().ingredients();
    }

    static ItemStack preview(Recipe<?> recipe) {
        for (var display : recipe.display()) {
            if (display.result() instanceof SlotDisplay.ItemStackSlotDisplay output) {
                return output.stack().create();
            }
        }
        return ItemStack.EMPTY;
    }
}
