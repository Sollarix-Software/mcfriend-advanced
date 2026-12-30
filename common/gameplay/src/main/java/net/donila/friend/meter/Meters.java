package net.donila.friend.meter;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.donila.friend.entity.PlayerRelations;
import net.donila.friend.nodes.built.Belts;
import net.donila.friend.platform.CompanionTag;

public final class Meters implements CompanionTag.Stored {
    public static final String SATIETY = "сытость";
    public static final String RELATIONS = "отношения";
    public static final String ATTENTION = "желание внимания";
    public static final String ENERGY = "энергия";
    private final Map<String, Meter> all = new LinkedHashMap<>();
    private final Map<String, Integer> wasLevel = new LinkedHashMap<>();

    private Meters() {
    }

    public static Meters forBorya(double satietyPerMinute, double attentionPerMinute) {
        return forBorya(satietyPerMinute, attentionPerMinute, 0.0);
    }

    public static Meters forBorya(double satietyPerMinute, double attentionPerMinute, double energyPerMinute) {
        Meters meters = new Meters();
        meters.add(new Meter("сытость", 0.0, 10.0, 10.0, satietyPerMinute, Belts.of("сытость")));
        meters.add(PlayerRelations.neutral());
        meters.add(new Meter("желание внимания", 0.0, 10.0, 0.0, -attentionPerMinute, Belts.of("желание внимания")));
        meters.add(new Meter("энергия", 0.0, 10.0, 10.0, energyPerMinute, 1.0, 3.0, 5.0));
        return meters;
    }

    public void add(Meter meter) {
        this.all.put(meter.name(), meter);
        this.wasLevel.put(meter.name(), meter.level());
    }

    public Meter get(String name) {
        return this.all.get(name);
    }

    public double value(String name) {
        Meter meter = this.all.get(name);
        return meter == null ? 0.0 : meter.value();
    }

    public int level(String name) {
        Meter meter = this.all.get(name);
        return meter == null ? -1 : meter.level();
    }

    public boolean set(String name, double to) {
        Meter meter = this.all.get(name);
        if (meter == null) {
            return false;
        }

        meter.set(to);
        this.wasLevel.put(name, meter.level());
        return true;
    }

    public Collection<Meter> all() {
        return this.all.values();
    }

    public List<Meters.Change> tick() {
        List<Meters.Change> changes = null;

        for (Meter meter : this.all.values()) {
            meter.drain();
            int now = meter.level();
            int was = this.wasLevel.getOrDefault(meter.name(), now);
            if (now != was) {
                this.wasLevel.put(meter.name(), now);
                if (changes == null) {
                    changes = new ArrayList<>(2);
                }

                changes.add(new Meters.Change(meter, was, now));
            }
        }

        return changes == null ? List.of() : changes;
    }

    @Override
    public void writeState(CompanionTag tag) {
        CompanionTag mine = new CompanionTag();

        for (Meter meter : this.all.values()) {
            mine.putDouble(meter.name(), meter.value());
        }

        tag.put("Показатели", mine);
    }

    @Override
    public void readState(CompanionTag tag) {
        if (tag.contains("Показатели")) {
            CompanionTag mine = tag.child("Показатели");

            for (Meter meter : this.all.values()) {
                if (mine.contains(meter.name())) {
                    meter.set(mine.getDouble(meter.name()));
                }

                this.wasLevel.put(meter.name(), meter.level());
            }
        }
    }

    public record Change(Meter meter, int from, int to) {
        public boolean down() {
            return this.to < this.from;
        }
    }
}
