package net.donila.friend.task;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class StockProbe {
    public static void verify() {
        SimpleContainer box = new SimpleContainer(1);
        box.setItem(0, new ItemStack(Items.COBBLESTONE, 61));
        ItemStack rest = Excess.inBoxN(box, new ItemStack(Items.COBBLESTONE, 8));
        if (box.getItem(0).getCount() != 64 || rest.getCount() != 5) throw new AssertionError("partial deposit");
        rest = Excess.inBoxN(box, rest);
        if (rest.getCount() != 5 || box.getItem(0).getCount() != 64) throw new AssertionError("full container");
        box.setItem(0, new ItemStack(Items.DIRT, 1));
        rest = Excess.inBoxN(box, rest);
        if (rest.getCount() != 5 || box.getItem(0).getCount() != 1) throw new AssertionError("different item");
        System.out.println("CI_STOCK_TRANSFER_OK");
    }
}
