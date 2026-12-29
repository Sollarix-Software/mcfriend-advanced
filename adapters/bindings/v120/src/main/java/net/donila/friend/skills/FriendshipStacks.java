package net.donila.friend.skills;

import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Native stack codec for items embedded in mod-owned NBT. */
public final class FriendshipStacks extends StoredItems {
    private FriendshipStacks() {}

    static final boolean COMPONENTS = false;

    static CompoundTag upgrade(CompoundTag stored) { return stored; }

    static Tag encode(HolderLookup.Provider registries, ItemStack stack, CompoundTag prefix) {
        return stack.save(prefix);
    }

    static Optional<ItemStack> decode(HolderLookup.Provider registries, CompoundTag stored) {
        return Optional.of(ItemStack.of(stored));
    }
}
