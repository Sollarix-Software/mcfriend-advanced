package net.donila.friend.skills;

import java.util.List;
import java.util.Map;

/** Typed subset of NBT used by the skill record. */
public interface SkillTag {
    boolean contains(String key);
    int getInt(String key);
    long getLong(String key);
    boolean getBoolean(String key);
    List<String> strings(String key);
    List<Integer> integers(String key);
    Map<String, Long> longs(String key);

    void putInt(String key, int value);
    void putLong(String key, long value);
    void putBoolean(String key, boolean value);
    void putStrings(String key, List<String> values);
    void putIntegers(String key, List<Integer> values);
    void putLongs(String key, Map<String, Long> values);
}
