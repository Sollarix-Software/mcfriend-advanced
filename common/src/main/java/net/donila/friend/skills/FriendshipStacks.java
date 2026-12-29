package net.donila.friend.skills;

import com.mojang.serialization.Dynamic;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.ItemStack;

/** Native stack codec for items embedded in mod-owned NBT. */
public final class FriendshipStacks extends StoredItems {
    private FriendshipStacks() {}

    static final boolean COMPONENTS = true;
    // Embedded stacks have no vanilla parent schema to drive DataFixerUpper.
    private static final int LEGACY_ITEM_VERSION = 3465;

    static CompoundTag upgrade(CompoundTag stored) {
        int target = NbtUtils.getDataVersion(NbtUtils.addCurrentDataVersion(new CompoundTag()), 0);
        Tag updated = DataFixers.getDataFixer().update(References.ITEM_STACK,
            new Dynamic<Tag>(NbtOps.INSTANCE, stored.copy()), LEGACY_ITEM_VERSION, target).getValue();
        return (CompoundTag) updated;
    }

    static Tag encode(HolderLookup.Provider registries, ItemStack stack, CompoundTag prefix) {
        return stack.save(registries, prefix);
    }

    static Optional<ItemStack> decode(HolderLookup.Provider registries, CompoundTag stored) {
        return ItemStack.parse(registries, stored);
    }
}
