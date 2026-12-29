package net.donila.friend.item;

import net.minecraft.world.item.ItemStack;

/** Equipment scoring, combat and route planning all read the same enchantment levels. */
public final class Enchantments {
    private Enchantments() {}

    public static int power(ItemStack stack) {
        return EnchantmentAccess.levelN(stack, EnchantmentAccess.POWER);
    }

    public static int infinity(ItemStack stack) {
        return EnchantmentAccess.levelN(stack, EnchantmentAccess.INFINITY);
    }

    public static int protection(ItemStack stack) {
        return EnchantmentAccess.levelN(stack, EnchantmentAccess.PROTECTION);
    }

    public static double efficiency(ItemStack stack) {
        return PickaxeRules.efficiency(EnchantmentAccess.levelN(stack, EnchantmentAccess.EFFICIENCY));
    }
}
