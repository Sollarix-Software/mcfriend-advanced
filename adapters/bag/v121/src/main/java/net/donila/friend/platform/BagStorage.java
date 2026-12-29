package net.donila.friend.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;

/** Vanilla inventory codec for the existing Bag field. */
public abstract class BagStorage {
    BagStorage() {}

    public static void writeBag(Entity owner, SimpleContainer bag, CompoundTag nbt) {
        nbt.put("Bag", bag.createTag(owner.registryAccess()));
    }

    public static void readBag(Entity owner, SimpleContainer bag, CompoundTag nbt) {
        bag.fromTag(NbtCompat.list(nbt, "Bag", Tag.TAG_COMPOUND), owner.registryAccess());
    }
}
