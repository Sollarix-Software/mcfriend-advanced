package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.BoryaSkills;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.inventory.CraftingInventory;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

final class MineTorches extends TorchInventory {
    private final BoryaEntity who;
    private final SimpleInventory staged = new SimpleInventory(BoryaSkills.bagSlots());

    MineTorches(BoryaEntity who) {
        this.who = who;
        stage();
    }

    private static Part part(ItemStack stack) {
        if (stack.isEmpty() || stack.hasTag()) return null;
        if (stack.getItem() == Items.COAL || stack.getItem() == Items.CHARCOAL) return Part.FUEL;
        if (stack.getItem() == Items.STICK) return Part.STICK;
        if (stack.getItem() == Items.TORCH) return Part.TORCH;
        if (WoodenThings.plank(stack)) return Part.PLANK;
        if (WoodenThings.log(stack)) return Part.LOG;
        return null;
    }

    int size() { return staged.size(); }
    void copySlot(int i) { staged.setStack(i, who.bag().getStack(i).copy()); }
    int amount(int i) { return staged.getStack(i).getCount(); }
    Part ingredient(int i) { return part(staged.getStack(i)); }

    static boolean supply(BoryaEntity who, boolean commit) {
        return OwnMine.torches(who) >= 4 || new MineTorches(who).batch(commit);
    }

    @Override boolean craft(Part result, int first, int second) {
        if (!(who.getEntityWorld() instanceof ServerWorld)) return false;
        ServerWorld world = (ServerWorld)who.getEntityWorld();
        CraftingInventory grid = RecipeGrid.square(2);
        grid.setStack(0, staged.removeStack(first, 1));
        if (second >= 0) grid.setStack(2, staged.removeStack(second, 1));
        CraftingRecipe recipe = world.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, grid, world).orElse(null);
        if (recipe == null) return false;
        ItemStack output = recipe.craft(grid);
        if (output.getCount() != 4 || part(output) != result) return false;
        for (ItemStack rest : recipe.getRemainder(grid)) if (!rest.isEmpty()) return false;
        return staged.addStack(output.copy()).isEmpty();
    }

    void updateSlot(int i) {
        if (!ItemStack.areEqual(who.bag().getStack(i), staged.getStack(i))) who.bag().setStack(i, staged.getStack(i));
    }
    void changed() { who.bag().markDirty(); }
}
