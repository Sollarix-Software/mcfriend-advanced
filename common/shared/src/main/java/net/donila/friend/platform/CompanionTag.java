package net.donila.friend.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

/** Native storage boundary for the companion's persistent and synchronized state. */
public final class CompanionTag {
    public interface Stored {
        void writeState(CompanionTag state);
        void readState(CompanionTag state);
        default void save(CompoundTag tag) { writeState(new CompanionTag(tag)); }
        default void load(CompoundTag tag) { readState(new CompanionTag(tag)); }
    }

    private final CompoundTag tag;

    public CompanionTag() { this(new CompoundTag()); }
    public CompanionTag(CompoundTag tag) { this.tag = tag; }
    public CompoundTag value() { return tag; }
    public boolean isEmpty() { return tag.isEmpty(); }
    public boolean contains(String key) { return tag.contains(key); }
    public Set<String> keys() { return tag.getAllKeys(); }
    public CompanionTag child(String key) { return new CompanionTag(tag.getCompound(key)); }
    public void put(String key, CompanionTag child) { tag.put(key, child.value()); }
    public boolean getBoolean(String key) { return tag.getBoolean(key); }
    public void putBoolean(String key, boolean value) { tag.putBoolean(key, value); }
    public java.util.UUID uuid(String key) { return tag.hasUUID(key) ? tag.getUUID(key) : null; }
    public void putUuid(String key, java.util.UUID value) { tag.putUUID(key, value); }
    public long[] getLongArray(String key) { return NbtCompat.longs(tag, key); }
    public void putLongArray(String key, long[] array) { tag.putLongArray(key, array); }
    public int[] getIntArray(String key) { return NbtCompat.integers(tag, key); }
    public void putIntArray(String key, int[] array) { tag.putIntArray(key, array); }
    public int getInt(String key) { return tag.getInt(key); }
    public void putInt(String key, int value) { tag.putInt(key, value); }
    public long getLong(String key) { return tag.getLong(key); }
    public void putLong(String key, long value) { tag.putLong(key, value); }
    public double getDouble(String key) { return tag.getDouble(key); }
    public void putDouble(String key, double value) { tag.putDouble(key, value); }
    public float getFloat(String key) { return tag.getFloat(key); }
    public void putFloat(String key, float value) { tag.putFloat(key, value); }
    public String getString(String key) { return tag.getString(key); }
    public void putString(String key, String value) { tag.putString(key, value); }

    public List<String> strings(String key) {
        ListTag said = NbtCompat.list(tag, key, 8);
        List<String> lines = new ArrayList<>(said.size());
        for (int i = 0; i < said.size(); i++) lines.add(said.getString(i));
        return lines;
    }

    public void putStrings(String key, Iterable<String> lines) {
        ListTag values = new ListTag();
        for (String line : lines) values.add(net.minecraft.nbt.StringTag.valueOf(line));
        tag.put(key, values);
    }

    public List<CompanionTag> children(String key) {
        ListTag list = NbtCompat.list(tag, key, 10);
        List<CompanionTag> entries = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) entries.add(new CompanionTag(list.getCompound(i)));
        return entries;
    }

    public void putChildren(String key, List<CompanionTag> entries) {
        ListTag list = new ListTag();
        for (CompanionTag entry : entries) list.add(entry.value());
        tag.put(key, list);
    }
}
