package net.donila.friend.task;

import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class StockProbe {
    public static void verify() {
        SimpleInventory box = new SimpleInventory(1);
        box.setStack(0, new ItemStack(Items.COBBLESTONE, 61));
        ItemStack rest = Excess.inBoxN(box, new ItemStack(Items.COBBLESTONE, 8));
        if (box.getStack(0).getCount() != 64 || rest.getCount() != 5) throw new AssertionError("partial deposit");
        rest = Excess.inBoxN(box, rest);
        if (rest.getCount() != 5 || box.getStack(0).getCount() != 64) throw new AssertionError("full container");
        box.setStack(0, new ItemStack(Items.DIRT, 1));
        rest = Excess.inBoxN(box, rest);
        if (rest.getCount() != 5 || box.getStack(0).getCount() != 1) throw new AssertionError("different item");
        System.out.println("CI_STOCK_TRANSFER_OK");
    }
}
