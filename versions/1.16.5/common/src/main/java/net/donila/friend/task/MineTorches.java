package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeType;
import net.minecraft.server.world.ServerWorld;

/** Preview on copies for the wheel, then recheck on the server at departure. */
final class MineTorches {
    private MineTorches() {}

    static boolean supply(BoryaEntity who, boolean commit) {
        if (OwnMine.torches(who) >= 4) return true;
        if (!(who.getEntityWorld() instanceof ServerWorld)) return false;
        ServerWorld world = (ServerWorld)who.getEntityWorld();
        int fuel = -1, stick = -1, output = -1;
        int slots = BoryaSkills.bagSlots();
        for (int i = 0; i < slots; i++) {
            ItemStack item = who.bag().getStack(i);
            if (item.isEmpty()) {
                if (output < 0) output = i;
            } else if (!item.hasTag()) {
                if (item.getItem() == Items.STICK && (stick < 0 || item.getCount() == 1)) stick = i;
                if ((item.getItem() == Items.COAL || item.getItem() == Items.CHARCOAL)
                        && (fuel < 0 || item.getCount() == 1)) fuel = i;
                if (item.getItem() == Items.TORCH && item.getCount() <= item.getMaxCount() - 4) output = i;
            }
        }
        if (fuel < 0 || stick < 0) return false;
        ItemStack coal = who.bag().getStack(fuel);
        ItemStack wood = who.bag().getStack(stick);
        if (output < 0 && coal.getCount() == 1) output = fuel;
        if (output < 0 && wood.getCount() == 1) output = stick;
        if (output < 0) return false;

        CraftingInventory grid = RecipeGrid.square(2);
        grid.setStack(0, new ItemStack(coal.getItem()));
        grid.setStack(2, new ItemStack(Items.STICK));
        CraftingRecipe recipe = world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, grid, world).orElse(null);
        if (recipe == null) return false;
        ItemStack result = recipe.craft(grid);
        if (result.getItem() != Items.TORCH || result.getCount() != 4 || result.hasTag()) return false;
        for (ItemStack rest : recipe.getRemainder(grid)) if (!rest.isEmpty()) return false;
        if (!commit) return true;

        coal.decrement(1);
        wood.decrement(1);
        ItemStack target = who.bag().getStack(output);
        if (target.isEmpty()) who.bag().setStack(output, result.copy());
        else target.increment(4);
        who.bag().markDirty();
        return true;
    }
}
