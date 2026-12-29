package net.donila.friend.move;

import net.donila.friend.item.Enchantments;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

public final class MiningToolProbe {
    private MiningToolProbe() {}

    public static void verify() {
        var tool = new ItemStack(Items.DIAMOND_PICKAXE);
        tool.enchant(net.minecraft.world.item.enchantment.Enchantments.BLOCK_EFFICIENCY, 3);
        if (Breaking.bonus(tool, 0) != 10 || Breaking.bonus(tool, 2) != 12
                || Breaking.bonus(new ItemStack(Items.IRON_PICKAXE), 2) != 2) {
            throw new AssertionError("mining bonus followed the equipped tool into the bag");
        }
        var bow = new ItemStack(Items.BOW);
        bow.enchant(net.minecraft.world.item.enchantment.Enchantments.POWER_ARROWS, 4);
        if (Enchantments.power(bow) != 4 || Enchantments.power(tool) != 0) throw new AssertionError("bow power");
        // Shears on cobweb use a fixed vanilla speed, independent of datapack tags.
        var shears = new ItemStack(Items.SHEARS);
        shears.enchant(net.minecraft.world.item.enchantment.Enchantments.BLOCK_EFFICIENCY, 3);
        var web = Blocks.COBWEB.defaultBlockState();
        double ticks = Breaking.perHardness(web, shears, 2, 1, true);
        if (Math.abs(ticks - 30.0 / (15 + 10 + 2)) > 1E-8) throw new AssertionError("mining speed " + ticks);
        if (Breaking.perHardness(web, ItemStack.EMPTY, 8, 1, true)
                != Breaking.perHardness(web, ItemStack.EMPTY, 0, 1, true)) throw new AssertionError("bare hand");
    }
}
