package net.donila.friend.task;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

/** One spherical pass. The adapter classifies the current block and only snapshots matches. */
final class LandmarkScan {
    enum Marker {
        SPAWNER, RAIL, SUPPORT, WEB, BOOKS, FRAME, SHRIEKER, TRIAL, VAULT,
        CRYSTAL, AMETHYST, BONE, OBSIDIAN, SCULK, MOSS, HALL
    }

    interface Probe { Marker at(int dx, int dy, int dz); }

    private LandmarkScan() {}

    static <P> LandmarkView<P> inspect(Probe classify, Supplier<P> position, Comparator<P> nearest) {
        EnumMap<Marker, List<P>> found = new EnumMap<>(Marker.class);
        for (Marker kind : Marker.values()) found.put(kind, new ArrayList<>());
        int radius = 10;
        for (int x = -radius; x <= radius; x++) {
            for (int y = -radius; y <= radius; y++) {
                for (int z = -radius; z <= radius; z++) {
                    if (x * x + y * y + z * z > radius * radius) continue;
                    Marker kind = classify.at(x, y, z);
                    if (kind != null) found.get(kind).add(position.get());
                }
            }
        }
        for (List<P> list : found.values()) list.sort(nearest);
        return new LandmarkView<>(found.get(Marker.SPAWNER), found.get(Marker.RAIL), found.get(Marker.SUPPORT),
            found.get(Marker.WEB), found.get(Marker.BOOKS), found.get(Marker.FRAME), found.get(Marker.SHRIEKER),
            found.get(Marker.TRIAL), found.get(Marker.VAULT), found.get(Marker.CRYSTAL), found.get(Marker.AMETHYST),
            found.get(Marker.BONE), found.get(Marker.OBSIDIAN), found.get(Marker.SCULK), found.get(Marker.MOSS),
            found.get(Marker.HALL));
    }

    static <I> I warning(boolean slime, boolean magmaCube, boolean breeze, boolean warden,
            I slimeLine, I breezeLine, I wardenLine) {
        if (slime && !magmaCube) return slimeLine;
        if (breeze) return breezeLine;
        return warden ? wardenLine : null;
    }

    static <D> boolean geode(D[] directions, java.util.function.BiFunction<D, Integer, Boolean> wall) {
        int walls = 0;
        for (D direction : directions) {
            for (int step = 1; step <= 5; step++) {
                Boolean geode = wall.apply(direction, step);
                if (geode == null) continue;
                if (geode) walls++;
                break;
            }
        }
        return walls >= 4;
    }

    interface Point<V> { V make(double x, double y, double z); }

    static <P,V> V middle(List<P> cells, java.util.function.ToIntFunction<P> x, java.util.function.ToIntFunction<P> y,
            java.util.function.ToIntFunction<P> z, Point<V> point) {
        double sx = 0, sy = 0, sz = 0;
        for (P cell : cells) {
            sx += x.applyAsInt(cell) + 0.5;
            sy += y.applyAsInt(cell) + 0.5;
            sz += z.applyAsInt(cell) + 0.5;
        }
        return point.make(sx / cells.size(), sy / cells.size(), sz / cells.size());
    }

    static <T,P> P lava(T player, java.util.function.ToDoubleFunction<T> distance,
            java.util.function.Predicate<T> onEdge, java.util.function.Function<T, P> seenByPlayer,
            Supplier<P> seenByCompanion) {
        if (player == null || distance.applyAsDouble(player) > 8.0 || !onEdge.test(player)) return null;
        P at = seenByPlayer.apply(player);
        return at != null ? at : seenByCompanion.get();
    }

    static float quiet(boolean stealth) { return stealth ? 0.33333334F : 1.0F; }
}
