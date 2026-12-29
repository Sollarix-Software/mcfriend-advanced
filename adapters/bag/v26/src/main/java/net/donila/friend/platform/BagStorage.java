package net.donila.friend.platform;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Vanilla inventory codec for the existing Bag field. */
public abstract class BagStorage {
    BagStorage() {}

    public static void writeBag(Entity owner, SimpleContainer bag, ValueOutput nbt) {
        bag.storeAsItemList(nbt.list("Bag", ItemStack.CODEC));
    }

    public static void readBag(Entity owner, SimpleContainer bag, ValueInput nbt) {
        bag.fromItemList(nbt.listOrEmpty("Bag", ItemStack.CODEC));
    }
}
