/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.item;
import net.minecraft.enchantment.EnchantmentHelper;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.ItemStack;

public final class Enchantments {
    private Enchantments() {
    }

    public static int levelN(ItemStack thing2, Enchantment enchant) {
        return EnchantmentHelper.getLevel(enchant, thing2);
    }

    public static double efficiency(ItemStack thing2) {
        int by = Enchantments.levelN(thing2, net.minecraft.enchantment.Enchantments.EFFICIENCY);
        return PickaxeRules.efficiency(by);
    }
}
