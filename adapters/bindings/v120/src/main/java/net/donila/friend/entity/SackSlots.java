package net.donila.friend.entity;
import net.minecraft.world.item.ItemStack;

abstract class SackSlots extends SackRules<ItemStack> {
    @Override public void setChanged() {
        if (!writingSlot()) super.setChanged();
    }

    @Override void storeSlot(int slot, ItemStack value) { super.setItem(slot, value); }
}
