package net.donila.friend.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public final class FabricPortTags {
    private FabricPortTags() {
    }

    public static boolean contains(CompoundTag compound, String key, int type) {
        Tag value = compound.get(key);
        return value != null && value.getId() == type;
    }

    public static ListTag list(CompoundTag compound, String key, int elementType) {
        ListTag values = compound.getListOrEmpty(key);
        for (Tag value : values) {
            if (value.getId() != elementType) {
                return new ListTag();
            }
        }
        return values;
    }
}
