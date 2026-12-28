package net.donila.friend.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

public final class NbtCompat {
    private NbtCompat() {
    }

    public static int[] integers(CompoundTag compound, String key) {
        return compound.getIntArray(key).orElseGet(() -> new int[0]);
    }

    public static long[] longs(CompoundTag compound, String key) {
        return compound.getLongArray(key).orElseGet(() -> new long[0]);
    }

    public static boolean flag(CompoundTag compound, String key) {
        return compound.getBooleanOr(key, false);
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
