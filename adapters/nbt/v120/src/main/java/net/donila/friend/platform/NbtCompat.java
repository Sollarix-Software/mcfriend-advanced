package net.donila.friend.platform;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

public final class NbtCompat {
    private NbtCompat() {
    }

    public static int[] integers(CompoundTag compound, String key) {
        return compound.getIntArray(key);
    }

    public static long[] longs(CompoundTag compound, String key) {
        return compound.getLongArray(key);
    }

    public static boolean flag(CompoundTag compound, String key) {
        return compound.getBoolean(key);
    }

    public static boolean contains(CompoundTag compound, String key, int type) {
        return compound.contains(key, type);
    }

    public static ListTag list(CompoundTag compound, String key, int elementType) {
        return compound.getList(key, elementType);
    }
}
