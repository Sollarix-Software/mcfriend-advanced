package net.donila.friend.item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public final class EnchantmentAccess {
    private EnchantmentAccess() {}

    public static final Enchantment PROTECTION = Enchantments.ALL_DAMAGE_PROTECTION;
    public static final Enchantment POWER = Enchantments.POWER_ARROWS;
    public static final Enchantment INFINITY = Enchantments.INFINITY_ARROWS;
    public static final Enchantment EFFICIENCY = Enchantments.BLOCK_EFFICIENCY;
    public static final Enchantment SHARPNESS = Enchantments.SHARPNESS;
    public static final Enchantment SMITE = Enchantments.SMITE;

    public static int levelN(ItemStack thing2, Enchantment enchant) {
        return EnchantmentHelper.getItemEnchantmentLevel(enchant, thing2);
    }
}
