package net.donila.friend.entity;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ArmorProbe {
    private ArmorProbe() {}

    public static void verify() {
        for (float[] pair : new float[][]{{-1, 0}, {0, 0}, {0.5F, 1}, {7.99F, 1}, {8, 2}, {23, 5}}) {
            if (CompanionState.armorWear(pair[0]) != pair[1]) throw new AssertionError("armor wear for " + pair[0]);
        }
        var iron = new ItemStack(Items.IRON_HELMET);
        var netherite = new ItemStack(Items.NETHERITE_CHESTPLATE);
        if (!CompanionBindings.canWear(iron, true) || !CompanionBindings.canWear(netherite, false)
                || CompanionBindings.canWear(netherite, true) || CompanionBindings.canWear(ItemStack.EMPTY, false)
                || CompanionBindings.canWear(new ItemStack(Items.ELYTRA), false)) {
            throw new AssertionError("armor type or fire protection");
        }
        iron.getOrCreateTag().putBoolean("Unbreakable", true);
        if (CompanionBindings.canWear(iron, false)) throw new AssertionError("unbreakable armor");
    }
}
