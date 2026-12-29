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

    // A component codec only sees id, count and components. Never silently strip
    // extra legacy root payloads (e.g. ForgeCaps) while converting Count/tag.
    // Место, Slot and Даритель belong to the outer inventory or gift record.
    private static boolean migratable(CompoundTag stored) {
        for (String key : stored.getAllKeys()) {
            switch (key) {
                case "id", "Count", "tag", "DataVersion", "Место", "Slot", "Даритель" -> {}
                default -> {
                    if (!(stored.get(key) instanceof CompoundTag extra) || !extra.isEmpty()) return false;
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
            CompoundTag data = stored;
            if (legacy && FriendshipStacks.COMPONENTS) {
                if (!migratable(stored)) return ItemStack.EMPTY;
                data = FriendshipStacks.upgrade(stored);
            }
            // Do not feed an unconverted item to a codec that would accept only its id.
            if (FriendshipStacks.COMPONENTS && (data.contains("Count") || data.contains("tag"))) return ItemStack.EMPTY;
            ItemStack item = FriendshipStacks.decode(registries, data).orElse(ItemStack.EMPTY);
            return item.getCount() == count ? item : ItemStack.EMPTY;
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
