/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.wood;

import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.item.Enchantments;
import net.minecraft.block.Blocks;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ToolItem;
import net.minecraft.item.ToolMaterials;

public final class Axes extends AxeChoice {
    private Axes() {
    }

    public static int tier(ItemStack than) {
        Item item;
        if (than.isEmpty() || !(than.getItem() instanceof AxeItem) || !((item = than.getItem()) instanceof ToolItem)) {
            return 0;
        }
        ToolItem t = (ToolItem)item;
        return grade(t.getMaterial(), ToolMaterials.WOOD, ToolMaterials.STONE, ToolMaterials.GOLD,
                ToolMaterials.IRON, ToolMaterials.DIAMOND);
    }

    public static boolean fit(ItemStack axe) { return allowed(tier(axe)); }

    public static double speed(ItemStack axe) {
        double with = axe.getMiningSpeedMultiplier(Blocks.OAK_LOG.getDefaultState());
        return with > 1.0 ? with + Enchantments.efficiency(axe) : with;
    }

    public static int rank(ItemStack axe) {
        return tier(axe) == 0 ? 0 : score(gold(axe), speed(axe));
    }

    private static boolean gold(ItemStack axe) {
        ToolItem t;
        Item item = axe.getItem();
        return item instanceof ToolItem && (t = (ToolItem)item).getMaterial() == ToolMaterials.GOLD;
    }

    public static ItemStack best2(WalkerEntity who) {
        return choose(who.getMainHandStack(), ItemStack.EMPTY, who.bag().size(),
                who.bag()::getStack, Axes::tier, Axes::rank);
    }

    public static int tierBy(WalkerEntity who) {
        return highest(who.getMainHandStack(), who.bag().size(), who.bag()::getStack, Axes::tier);
    }
}
