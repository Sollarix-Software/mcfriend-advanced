package net.donila.friend.item;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public final class EnchantmentAccess {
    private EnchantmentAccess() {}

    public static final ResourceKey<Enchantment> PROTECTION = Enchantments.PROTECTION;
    public static final ResourceKey<Enchantment> POWER = Enchantments.POWER;
    public static final ResourceKey<Enchantment> INFINITY = Enchantments.INFINITY;
    public static final ResourceKey<Enchantment> EFFICIENCY = Enchantments.EFFICIENCY;
    public static final ResourceKey<Enchantment> SHARPNESS = Enchantments.SHARPNESS;
    public static final ResourceKey<Enchantment> SMITE = Enchantments.SMITE;

    public static int levelN(ItemStack thing2, ResourceKey<Enchantment> enchant) {
        for (Entry<Holder<Enchantment>> ch : thing2.getEnchantments().entrySet()) {
            if (ch.getKey().is(enchant)) {
                return ch.getIntValue();
            }
        }

        return 0;
    }
}
