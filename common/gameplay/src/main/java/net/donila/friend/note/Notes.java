package net.donila.friend.note;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.donila.friend.platform.CompanionTag;

public final class Notes implements CompanionTag.Stored {
    private final Map<String, Boolean> flags = new HashMap<>();
    private final Map<String, Long> marks = new HashMap<>();
    private final Map<String, Integer> counters = new HashMap<>();

    public boolean flag(String name) {
        return Boolean.TRUE.equals(this.flags.get(name));
    }

    public void flag(String name, boolean on) {
        if (on) {
            this.flags.put(name, true);
        } else {
            this.flags.remove(name);
        }
    }

    public boolean mark(String name, long now) {
        Long until = this.marks.get(name);
        if (until == null) {
            return false;
        } else if (now > until) {
            this.marks.remove(name);
            return false;
        } else {
            return true;
        }
    }

    public void mark(String name, double seconds, long now) {
        if (seconds <= 0.0) {
            this.marks.remove(name);
        } else {
            this.marks.put(name, now + Math.round(seconds * 20.0));
        }
    }

    public int count(String name) {
        return this.counters.getOrDefault(name, 0);
    }

    public void bump(String name) {
        this.counters.merge(name, 1, Integer::sum);
    }

    public void reset(String name) {
        this.counters.remove(name);
    }

    public void resetAll() {
        this.counters.clear();
    }

    public void tidy(long now) {
        Iterator<Entry<String, Long>> walk = this.marks.entrySet().iterator();

        while (walk.hasNext()) {
            if (now > walk.next().getValue()) {
                walk.remove();
            }
        }
    }

    public String say() {
        return String.format("флагов %d, меток %d, счётчиков %d", this.flags.size(), this.marks.size(), this.counters.size());
    }

    @Override
    public void writeState(CompanionTag tag) {
        CompanionTag mine = new CompanionTag();

        for (Entry<String, Boolean> one : this.flags.entrySet()) {
            if (Boolean.TRUE.equals(one.getValue())) {
                mine.putBoolean(one.getKey(), true);
            }
        }

        tag.put("Заметки", mine);
    }

    @Override
    public void readState(CompanionTag tag) {
        this.flags.clear();
        this.marks.clear();
        this.counters.clear();
        if (tag.contains("Заметки")) {
            CompanionTag mine = tag.child("Заметки");

            for (String name : mine.keys()) {
                if (mine.getBoolean(name)) {
                    this.flags.put(name, true);
                }
            }
        }
    }
}
