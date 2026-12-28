package net.donila.friend.entity;
import net.donila.friend.item.Enchantments;
import net.minecraft.world.item.ItemStack;

abstract class SackSlots extends SackRules<ItemStack> {
    @Override void writeSlot(int slot, ItemStack value) { super.setItem(slot, value); }

    static int bowPower(ItemStack stack) { return Enchantments.levelN(stack, net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS); }
}
