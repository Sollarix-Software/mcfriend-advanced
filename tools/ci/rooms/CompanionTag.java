package net.donila.friend.platform;

import java.util.HashMap;
import java.util.Map;

/** In-memory equivalent of the scalar tag operations used by PersonalRoom. */
public final class CompanionTag {
    private final Map<String, Object> data = new HashMap<>();
    public boolean contains(String key) { return data.containsKey(key); }
    public void putLong(String key, long value) { data.put(key, value); }
    public void putInt(String key, int value) { data.put(key, value); }
    public void putString(String key, String value) { data.put(key, value); }
    public void putBoolean(String key, boolean value) { data.put(key, value); }
    public long getLong(String key) { return (long)data.getOrDefault(key, 0L); }
    public int getInt(String key) { return (int)data.getOrDefault(key, 0); }
    public String getString(String key) { return (String)data.getOrDefault(key, ""); }
    public boolean getBoolean(String key) { return (boolean)data.getOrDefault(key, false); }
}
