package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.platform.NbtCompat;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

public final class SkillNbt implements SkillTag {
    private final CompoundTag tag;

    public SkillNbt(CompoundTag tag) {
        this.tag = tag;
    }

    public boolean contains(String key) { return tag.contains(key); }
    public int getInt(String key) { return tag.getInt(key); }
    public void putInt(String key, int value) { tag.putInt(key, value); }
    public long getLong(String key) { return tag.getLong(key); }
    public void putLong(String key, long value) { tag.putLong(key, value); }
    public boolean getBoolean(String key) { return tag.getBoolean(key); }
    public void putBoolean(String key, boolean value) { tag.putBoolean(key, value); }

    public List<String> strings(String key) {
        ListTag list = NbtCompat.list(tag, key, 8);
        List<String> result = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) result.add(list.getString(i));
        return List.copyOf(result);
    }

    public void putStrings(String key, List<String> values) {
        ListTag list = new ListTag();
        for (String value : values) list.add(StringTag.valueOf(value));
        tag.put(key, list);
    }

    public List<Integer> integers(String key) {
        ListTag list = NbtCompat.list(tag, key, 3);
        List<Integer> result = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) result.add(list.getInt(i));
        return List.copyOf(result);
    }

    public void putIntegers(String key, List<Integer> values) {
        ListTag list = new ListTag();
        for (Integer value : values) list.add(IntTag.valueOf(value));
        tag.put(key, list);
    }

    public Map<String, Long> longs(String key) {
        CompoundTag entries = tag.getCompound(key);
        Map<String, Long> result = new HashMap<>();
        for (String id : entries.getAllKeys()) result.put(id, entries.getLong(id));
        return result;
    }

    public void putLongs(String key, Map<String, Long> values) {
        CompoundTag entries = new CompoundTag();
        values.forEach(entries::putLong);
        tag.put(key, entries);
    }
}
