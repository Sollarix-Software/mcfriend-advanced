package net.donila.friend.skills;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtInt;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;

public final class SkillNbt implements SkillTag {
    private final NbtCompound tag;

    public SkillNbt(NbtCompound tag) {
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
        NbtList list = tag.getList(key, 8);
        List<String> result = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) result.add(list.getString(i));
        return List.copyOf(result);
    }

    public void putStrings(String key, List<String> values) {
        NbtList list = new NbtList();
        for (String value : values) list.add(NbtString.of(value));
        tag.put(key, list);
    }

    public List<Integer> integers(String key) {
        NbtList list = tag.getList(key, 3);
        List<Integer> result = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) result.add(list.getInt(i));
        return List.copyOf(result);
    }

    public void putIntegers(String key, List<Integer> values) {
        NbtList list = new NbtList();
        for (Integer value : values) list.add(NbtInt.of(value));
        tag.put(key, list);
    }

    public Map<String, Long> longs(String key) {
        NbtCompound entries = tag.getCompound(key);
        Map<String, Long> result = new HashMap<>();
        for (String id : entries.getKeys()) result.put(id, entries.getLong(id));
        return result;
    }

    public void putLongs(String key, Map<String, Long> values) {
        NbtCompound entries = new NbtCompound();
        values.forEach(entries::putLong);
        tag.put(key, entries);
    }
}
