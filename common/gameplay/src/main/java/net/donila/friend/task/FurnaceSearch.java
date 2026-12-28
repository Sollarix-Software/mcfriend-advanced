package net.donila.friend.task;
import java.util.UUID;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.IntFunction;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.function.ObjIntConsumer;

/** Scan loaded sections only, prefer players with the furnace open, and bound debt recovery. */
abstract class FurnaceSearch<P, C, S> {
    abstract C chunk(int x, int z);
    abstract int sections(C chunk);
    abstract S section(C chunk, int index);
    abstract int lower(C chunk, int index);
    abstract boolean possible(S section);
    abstract boolean furnace(S section, int x, int y, int z);
    abstract P pos(int x, int y, int z);
    abstract boolean free(P pos);

    final P nearby(int x, int y, int z, P except) {
        P best = null;
        double nearest = 1024.0;
        for (int cx = (x - 32) >> 4; cx <= (x + 32) >> 4; cx++) {
            for (int cz = (z - 32) >> 4; cz <= (z + 32) >> 4; cz++) {
                C chunk = chunk(cx, cz);
                if (chunk == null) continue;
                for (int i = 0; i < sections(chunk); i++) {
                    int bottom = lower(chunk, i);
                    if (Math.abs(bottom + 8 - y) > 24) continue;
                    S section = section(chunk, i);
                    if (section == null || !possible(section)) continue;
                    for (int a = 0; a < 16; a++) {
                        for (int b = 0; b < 16; b++) {
                            for (int c = 0; c < 16; c++) {
                                if (!furnace(section, a, b, c)) continue;
                                int px = cx * 16 + a, py = bottom + b, pz = cz * 16 + c;
                                int dx = px - x, dy = py - y, dz = pz - z;
                                double distance = dx * dx + dy * dy + dz * dz;
                                if (distance > nearest) continue;
                                P at = pos(px, py, pz);
                                if (at.equals(except) || !free(at)) continue;
                                best = at;
                                nearest = distance;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    static <U> U user(Iterable<U> players, Predicate<U> active, ToDoubleFunction<U> distance, Predicate<U> menu) {
        U withMenu = null, nearestPlayer = null;
        double nearestMenu = 64.0, nearest = 36.0;
        for (U player : players) {
            if (!active.test(player)) continue;
            double d = distance.applyAsDouble(player);
            if (menu.test(player) && d <= nearestMenu) {
                nearestMenu = d;
                withMenu = player;
            }
            if (d <= nearest) {
                nearest = d;
                nearestPlayer = player;
            }
        }
        return withMenu != null ? withMenu : nearestPlayer;
    }

    static <T> int recover(int amount, T cursor, int slots, IntFunction<T> stack,
            Predicate<T> matches, Predicate<T> substitute, ToIntFunction<T> count, ObjIntConsumer<T> remove) {
        int left = amount;
        if (matches.test(cursor)) {
            int take = Math.min(left, count.applyAsInt(cursor));
            remove.accept(cursor, take);
            left -= take;
        }
        for (int pass = 0; pass < 2 && left > 0; pass++) {
            Predicate<T> accepts = pass == 0 ? matches : substitute;
            for (int i = 0; i < slots && left > 0; i++) {
                T item = stack.apply(i);
                if (!accepts.test(item)) continue;
                int take = Math.min(left, count.applyAsInt(item));
                remove.accept(item, take);
                left -= take;
            }
        }
        return amount - left;
    }

    static final class Breaks<P> {
        private final Map<P, Incident> recent = new HashMap<>();

        void record(P pos, UUID player, long now) {
            recent.values().removeIf(incident -> !incident.current(now));
            recent.put(pos, new Incident(player, now));
        }

        UUID take(P pos, long now) {
            Incident incident = recent.remove(pos);
            return incident != null && incident.current(now) ? incident.player : null;
        }
    }

    private static final class Incident {
        final UUID player;
        final long when;
        Incident(UUID player, long when) { this.player = player; this.when = when; }
        boolean current(long now) { return now >= when && now - when <= 200L; }
    }
}
