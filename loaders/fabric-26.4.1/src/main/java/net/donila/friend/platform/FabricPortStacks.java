package net.donila.friend.platform;

import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Keep the slot in the same compound as the item, as in the older inventory format. */
public final class FabricPortStacks {
    private FabricPortStacks() {}

    public static Tag save(ItemStack stack, HolderLookup.Provider registries) {
        return save(stack, registries, new CompoundTag());
    }

    public static Tag save(ItemStack stack, HolderLookup.Provider registries, CompoundTag prefix) {
        return ItemStack.CODEC.encode(stack, registries.createSerializationContext(NbtOps.INSTANCE), prefix)
                .getOrThrow();
    }

    public static Optional<ItemStack> parse(HolderLookup.Provider registries, Tag tag) {
        return ItemStack.CODEC.parse(registries.createSerializationContext(NbtOps.INSTANCE), tag).result();
    }
}
