package net.donila.friend.skills;

import java.util.Optional;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

public final class FriendshipStacks {
    private FriendshipStacks() {}

    static Tag save(BoryaEntity borya, ItemStack stack) {
        return stack.save(new CompoundTag());
    }

    static Optional<ItemStack> load(BoryaEntity borya, CompoundTag tag) {
        return Optional.of(ItemStack.of(tag)).filter(stack -> !stack.isEmpty());
    }

    public static Tag save(net.minecraft.core.HolderLookup.Provider registries, ItemStack stack) {
        return stack.save(new CompoundTag());
    }

    public static ItemStack read(net.minecraft.core.HolderLookup.Provider registries, CompoundTag stored) {
        return ItemStack.of(stored);
    }
}
