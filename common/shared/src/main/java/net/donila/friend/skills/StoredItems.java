package net.donila.friend.skills;

import net.donila.friend.platform.NbtCompat;
import net.minecraft.nbt.ListTag;
import java.util.Optional;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Same save and recovery policy for inventory, gifts, rescued loot and orders. */
public abstract class StoredItems {
    StoredItems() {}

    static Tag save(BoryaEntity borya, ItemStack stack) {
        return save(borya.level().registryAccess(), stack);
    }

    static Optional<ItemStack> load(BoryaEntity borya, CompoundTag tag) {
        return Optional.of(read(borya.level().registryAccess(), tag)).filter(stack -> !stack.isEmpty());
    }

    public static Tag save(HolderLookup.Provider registries, ItemStack stack) {
        return save(registries, stack, new CompoundTag());
    }

    public static Tag save(HolderLookup.Provider registries, ItemStack stack, CompoundTag prefix) {
        return FriendshipStacks.encode(registries, stack, prefix);
    }

    // A valid item ID and count do not prove that the local loader understood
    // extra root fields (e.g. ForgeCaps). Check the codec actually used here,
    // also when the game version did not change. Slot and donor belong to the
    // enclosing record and are deliberately absent from a bare stack.
    static boolean retainsExtras(CompoundTag stored, java.util.function.Supplier<Tag> encode) {
        CompoundTag written = null;
        for (String key : stored.getAllKeys()) {
            switch (key) {
                case "id", "Count", "tag", "count", "components", "DataVersion", "Место", "Slot", "Даритель" -> {}
                default -> {
                    // Legacy worlds may include empty capability containers on ordinary items.
                    if (stored.get(key) instanceof CompoundTag empty && empty.isEmpty()) continue;
                    if (written == null) written = (CompoundTag)encode.get();
                    if (!java.util.Objects.equals(stored.get(key), written.get(key))) return false;
                }
            }
        }
        return true;
    }

    /** Empty means the caller must keep the original entry for recovery. */
    public static ItemStack read(HolderLookup.Provider registries, CompoundTag stored) {
        try {
            boolean legacy = stored.contains("Count") || stored.contains("tag");
            boolean modern = stored.contains("count") || stored.contains("components");
            if (modern && (legacy || !FriendshipStacks.COMPONENTS)) return ItemStack.EMPTY;
            int count = legacy ? stored.getInt("Count") : stored.contains("count") ? stored.getInt("count") : 1;
            if (count < 1) return ItemStack.EMPTY;
            // Some native readers mutate their input. Keep the recovery record pristine.
            CompoundTag data = legacy && FriendshipStacks.COMPONENTS ? FriendshipStacks.upgrade(stored) : stored.copy();
            // Do not feed an unconverted item to a codec that would accept only its id.
            if (FriendshipStacks.COMPONENTS && (data.contains("Count") || data.contains("tag"))) return ItemStack.EMPTY;
            ItemStack item = FriendshipStacks.decode(registries, data).orElse(ItemStack.EMPTY);
            if (item.getCount() != count) return ItemStack.EMPTY;
            return retainsExtras(stored, () -> save(registries, item)) ? item : ItemStack.EMPTY;
        } catch (RuntimeException invalid) {
            McFriend.LOGGER.warn("Could not decode stored item, retaining original data", invalid);
            return ItemStack.EMPTY;
        }
    }

    /** Unreadable records stay separate from usable inventory, including ownership metadata. */
    public static final class Recovery {
        private final String key;
        private ListTag entries = new ListTag();

        public Recovery(String key) { this.key = key; }

        public void load(CompoundTag root) {
            entries = NbtCompat.list(root, key, Tag.TAG_COMPOUND).copy();
        }

        public void save(CompoundTag root) {
            if (!entries.isEmpty()) root.put(key, entries.copy());
        }

        public void keep(CompoundTag entry) {
            entries.add(entry.copy());
            McFriend.LOGGER.warn("Stored unreadable companion item in {}", key);
        }
    }
}
