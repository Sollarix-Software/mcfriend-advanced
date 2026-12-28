package net.donila.friend.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;

/** Native storage boundary for the companion's persistent and synchronized state. */
public final class CompanionTag {
    public interface Stored {
        void writeState(CompanionTag state);
        void readState(CompanionTag state);
        default void save(NbtCompound tag) { writeState(new CompanionTag(tag)); }
        default void load(NbtCompound tag) { readState(new CompanionTag(tag)); }
    }

    private final NbtCompound tag;

    public CompanionTag() { this(new NbtCompound()); }
    public CompanionTag(NbtCompound tag) { this.tag = tag; }
    public NbtCompound value() { return tag; }
    public boolean isEmpty() { return tag.isEmpty(); }
    public boolean contains(String key) { return tag.contains(key); }
    public Set<String> keys() { return tag.getKeys(); }
    public CompanionTag child(String key) { return new CompanionTag(tag.getCompound(key)); }
    public void put(String key, CompanionTag child) { tag.put(key, child.value()); }
    public boolean getBoolean(String key) { return tag.getBoolean(key); }
    public void putBoolean(String key, boolean value) { tag.putBoolean(key, value); }
    public java.util.UUID uuid(String key) { return tag.containsUuid(key) ? tag.getUuid(key) : null; }
    public void putUuid(String key, java.util.UUID value) { tag.putUuid(key, value); }
    public long[] getLongArray(String key) { return tag.getLongArray(key); }
    public void putLongArray(String key, long[] array) { tag.putLongArray(key, array); }
    public int[] getIntArray(String key) { return tag.getIntArray(key); }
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
        NbtList said = tag.getList(key, 8);
        List<String> lines = new ArrayList<>(said.size());
        for (int i = 0; i < said.size(); i++) lines.add(said.getString(i));
        return lines;
    }

    public void putStrings(String key, Iterable<String> lines) {
        NbtList values = new NbtList();
        for (String line : lines) values.add(net.minecraft.nbt.NbtString.of(line));
        tag.put(key, values);
    }

    public List<CompanionTag> children(String key) {
        NbtList list = tag.getList(key, 10);
        List<CompanionTag> entries = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) entries.add(new CompanionTag(list.getCompound(i)));
        return entries;
    }

    public void putChildren(String key, List<CompanionTag> entries) {
        NbtList list = new NbtList();
        for (CompanionTag entry : entries) list.add(entry.value());
        tag.put(key, list);
    }
}
