package net.donila.friend.entity;
import net.minecraft.world.item.ItemStack;

abstract class SackSlots extends SackRules<ItemStack> {
    @Override void writeSlot(int slot, ItemStack value) { getItems().set(slot, value); }
}
