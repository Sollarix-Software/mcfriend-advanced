package net.donila.friend.perception;

import java.util.HashMap;
import java.util.Map;
import java.util.Locale;
import net.donila.friend.entity.BoryaEntity;

/** A precipitation sample is cached per biome cell during a scan, never across ticks. */
public abstract class WeatherStudy<W, P, R> {
    public static final int FAR = 32;
    static final int INSPECTS = 20;
    private Weather.Summary current = Weather.Summary.CLEARLY;
    private Weather.Pillar around;
    private int toInspect;
    private boolean storm;

    abstract W world(BoryaEntity who);
    abstract P feet(BoryaEntity who);
    abstract P headOf(BoryaEntity who);
    abstract boolean stormNearby(BoryaEntity who);
    abstract boolean raining(W world);
    abstract boolean loaded(W world, int x, int z);
    abstract int x(P pos);
    abstract int y(P pos);
    abstract int z(P pos);
    abstract int height(W world, int x, int z);
    abstract P at(int x, int y, int z);
    abstract P top(W world, P feet);
    abstract long biomeKey(int x, int y, int z);
    abstract R sample(W world, int x, int y, int z);
    abstract R falling(W world, P pos);
    abstract R biome(W world, P pos);
    abstract R none();
    abstract R rain();
    abstract boolean snow(R precipitation);
    abstract boolean thunder(W world);

    final Precipitation kind(W world, R precipitation) {
        if (snow(precipitation)) return Precipitation.SNOW;
        return thunder(world) ? Precipitation.STORM : Precipitation.RAIN;
    }

    static Roof roof(boolean leaves, boolean fluid, boolean solid) {
        if (leaves) return Roof.LEAF;
        if (fluid) return Roof.WATER;
        return solid ? Roof.ROOF : Roof.NO;
    }

    abstract Weather.Roof cover(W world, int x, int y, int z);
    abstract Weather.Pillar pillar(P pos, R what, double distance);
    abstract R type(Weather.Pillar pillar);

    public final void tick(BoryaEntity who) {
        W level = world(who);
        P feet = feet(who);
        P head = headOf(who);
        if (--toInspect <= 0) {
            toInspect = INSPECTS;
            around = nearest(level, feet);
        }
        current = evaluate(level, feet, head, around);
        storm = !outsideRain() && stormNearby(who);
        if (storm) {
            P top = top(level, feet);
            int rise = y(top) - y(feet);
            current = rise > 0 && rise <= FAR
                ? sheltered(level, feet, head, top, Weather.Precipitation.STORM)
                : exposed(Weather.Precipitation.STORM);
        }
    }

    public final Weather.Summary now2() { return current; }
    public final boolean stormImposed() { return storm; }

    private boolean rainOrStorm() {
        return current.what() == Weather.Precipitation.RAIN || current.what() == Weather.Precipitation.STORM;
    }

    public final boolean outsideRain() {
        return rainOrStorm() && (current.where() == Weather.Where.ON_PREP_HIM_LOC || current.where() == Weather.Where.SHELTERED);
    }

    public final boolean inSheltered() { return outsideRain() && current.where() == Weather.Where.SHELTERED; }

    public final boolean inDryByRain() {
        return inSheltered() || rainOrStorm() && current.where() == Weather.Where.NEARBY;
    }

    private Weather.Summary exposed(Weather.Precipitation what) {
        return new Weather.Summary(what, Weather.Where.ON_PREP_HIM_LOC, Weather.Roof.NO, 0.0);
    }

    private Weather.Summary sheltered(W level, P feet, P head, P top, Weather.Precipitation what) {
        Weather.Roof roof = Weather.Roof.ROOF;
        for (int h = Math.max(y(feet) + 1, y(head)); h < y(top); h++) {
            Weather.Roof material = cover(level, x(feet), h, z(feet));
            if (material == Weather.Roof.NO) continue;
            roof = material;
            break;
        }
        return new Weather.Summary(what, Weather.Where.SHELTERED, roof, y(top) - y(feet));
    }

    final Weather.Summary evaluate(W level, P feet, P head, Weather.Pillar nearby) {
        if (!raining(level)) return Weather.Summary.CLEARLY;
        R low = falling(level, feet);
        R high = falling(level, head);
        R direct = low == rain() || high == rain() ? rain() : low != none() ? low : high;
        if (direct != none()) return exposed(kind(level, direct));
        P top = top(level, feet);
        int rise = y(top) - y(feet);
        R above = rise > 0 ? biome(level, top) : none();
        if (above != none() && (rise <= FAR || nearby != null)) {
            return sheltered(level, feet, head, top, kind(level, above));
        }
        if (above == none() && nearby != null) {
            return new Weather.Summary(kind(level, type(nearby)), Weather.Where.NEARBY, Weather.Roof.NO, nearby.far());
        }
        return Weather.Summary.CLEARLY;
    }

    final Weather.Pillar nearest(W level, P feet) {
        if (!raining(level)) return null;
        Weather.Pillar best = null;
        Map<Long, R> cells = new HashMap<>();
        for (int dx = -FAR; dx <= FAR; dx++) {
            for (int dz = -FAR; dz <= FAR; dz++) {
                int horizontal = dx * dx + dz * dz;
                if (horizontal > FAR * FAR) continue;
                int x = x(feet) + dx, z = z(feet) + dz;
                if (!loaded(level, x, z)) continue;
                int y = height(level, x, z);
                int dy = y - y(feet);
                double distance = Math.sqrt(horizontal + dy * dy);
                if (distance > FAR || best != null && distance >= best.far()) continue;
                R what = cells.computeIfAbsent(biomeKey(x, y, z), key -> sample(level, x, y, z));
                if (what != none()) best = pillar(at(x, y, z), what, distance);
            }
        }
        return best;
    }

    public enum Where {
        NO(""),
        ON_PREP_HIM_LOC("льёт на меня"),
        SHELTERED("в укрытии"),
        NEARBY("рядом");

        public final String word2;

        Where(String word2) {
            this.word2 = word2;
        }
    }

    public enum Roof {
        NO(""),
        ROOF("крышей"),
        LEAF("листвой"),
        WATER("водой");

        public final String word2;

        Roof(String word2) {
            this.word2 = word2;
        }
    }

    public enum Precipitation {
        CLEARLY("ясно"),
        RAIN("дождь"),
        STORM("гроза"),
        SNOW("снег");

        public final String word2;

        Precipitation(String word2) {
            this.word2 = word2;
        }
    }

    public record Summary(Precipitation what, Where where, Roof than, double far) {
        public static final Summary CLEARLY = new Summary(Precipitation.CLEARLY, Where.NO, Roof.NO, -1.0);

        public String word() {
            switch (where) {
                case NO: return what.word2;
                case ON_PREP_HIM_LOC: return what.word2 + ", " + where.word2;
                case SHELTERED: return what.word2 + ", " + where.word2 + " " + than.word2;
                case NEARBY: return String.format(Locale.ROOT, "%s рядом, %.0f бл", what.word2, far);
                default: throw new IllegalStateException(where.name());
            }
        }

        public boolean thatSame(Summary other) {
            return this.what == other.what && this.where == other.where && this.than == other.than;
        }
    }
}
