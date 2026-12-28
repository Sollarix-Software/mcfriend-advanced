package net.donila.friend.wood;

import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.item.Enchantments;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Blocks;

public final class Axes extends AxeChoice {
    private Axes() {
    }

    public static int tier(ItemStack than) {
        if (!(!than.isEmpty() && than.getItem() instanceof AxeItem && than.getItem() instanceof TieredItem t)) {
            return 0;
        }
        return grade(t.getTier(), Tiers.WOOD, Tiers.STONE, Tiers.GOLD, Tiers.IRON, Tiers.DIAMOND);
    }

    public static boolean fit(ItemStack axe) { return allowed(tier(axe)); }

    public static double speed(ItemStack axe) {
        double with = axe.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState());
        return with > 1.0 ? with + Enchantments.efficiency(axe) : with;
    }

    public static int rank(ItemStack axe) {
        return tier(axe) == 0 ? 0 : score(gold(axe), speed(axe));
    }

    private static boolean gold(ItemStack axe) {
        return axe.getItem() instanceof TieredItem t && t.getTier() == Tiers.GOLD;
    }

    public static ItemStack best2(WalkerEntity who) {
        return choose(who.getMainHandItem(), ItemStack.EMPTY, who.bag().getContainerSize(),
                who.bag()::getItem, Axes::tier, Axes::rank);
    }

    public static int tierBy(WalkerEntity who) {
        return highest(who.getMainHandItem(), who.bag().getContainerSize(), who.bag()::getItem, Axes::tier);
    }
}
