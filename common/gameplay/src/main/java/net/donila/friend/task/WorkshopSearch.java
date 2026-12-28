package net.donila.friend.task;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.HomeMemory;

/** Only scan resident chunks, and skip section palettes without a crafting table. */
abstract class WorkshopSearch<W, C, S, E, P, D> {
    abstract C chunk(W world, int x, int z);
    abstract Iterable<E> entities(C chunk);
    abstract S[] sections(C chunk);
    abstract P pos(E entity);
    abstract boolean chest(E entity);
    abstract boolean allowed(W world, P p, HomeMemory.Home home);
    abstract int lower(C chunk, int section);
    abstract boolean candidate(S section);
    abstract boolean table(S section, int x, int y, int z);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P position(int x, int y, int z);
    abstract P freeze(P p);
    abstract double distance(BoryaEntity who, P p);
    abstract boolean place(W world, BoryaEntity who, P p);
    abstract Iterable<D> horizontal();
    abstract P beside(P p, D side, int dy);
    abstract boolean stands(W world, P p);

    final List<P> storage(BoryaEntity who, W world) {
        HomeMemory.Home home = who.home().home();
        List<P> result = new ArrayList<>();
        if (home == null) return result;
        int cx = (int)Math.floor(home.x());
        int cz = (int)Math.floor(home.z());
        for (int sx = (cx - 24) >> 4; sx <= (cx + 24) >> 4; sx++) {
            for (int sz = (cz - 24) >> 4; sz <= (cz + 24) >> 4; sz++) {
                C chunk = chunk(world, sx, sz);
                if (chunk == null) continue;
                for (E entity : entities(chunk)) {
                    if (!chest(entity)) continue;
                    P p = pos(entity);
                    if (Math.abs(x(p) - cx) <= 24 && Math.abs(z(p) - cz) <= 24
                            && y(p) >= home.lower() - 1 && y(p) <= home.top() + 1
                            && allowed(world, p, home)) result.add(freeze(p));
                }
            }
        }
        result.sort(Comparator.comparingDouble(p -> distance(who, p)));
        return result;
    }

    final P nearby(W world, P center) {
        P best = null;
        int nearest = 32 * 32;
        int cx = x(center), cy = y(center), cz = z(center);
        for (int sx = (cx - 32) >> 4; sx <= (cx + 32) >> 4; sx++) {
            for (int sz = (cz - 32) >> 4; sz <= (cz + 32) >> 4; sz++) {
                C chunk = chunk(world, sx, sz);
                if (chunk == null) continue;
                S[] sections = sections(chunk);
                for (int i = 0; i < sections.length; i++) {
                    int base = lower(chunk, i);
                    S section = sections[i];
                    if (section == null || Math.abs(base + 8 - cy) > 24 || !candidate(section)) continue;
                    for (int x = 0; x < 16; x++) {
                        for (int y = 0; y < 16; y++) {
                            for (int z = 0; z < 16; z++) {
                                if (!table(section, x, y, z)) continue;
                                int dx = (sx << 4) + x - cx, dy = base + y - cy, dz = (sz << 4) + z - cz;
                                int d = dx * dx + dy * dy + dz * dz;
                                if (d <= nearest) {
                                    nearest = d;
                                    best = position(cx + dx, cy + dy, cz + dz);
                                }
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    final P site(W world, BoryaEntity who, P near) {
        P best = null;
        double score = Double.MAX_VALUE;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    double cost = Math.abs(Math.hypot(dx, dz) - 1.5) + Math.abs(dy) * 0.7;
                    if (cost >= score) continue;
                    P p = position(x(near) + dx, y(near) + dy, z(near) + dz);
                    if (place(world, who, p)) {
                        score = cost;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    final P approach(W world, BoryaEntity who, P table) {
        P best = table;
        double nearest = Double.MAX_VALUE;
        for (D side : horizontal()) {
            for (int dy = -1; dy <= 1; dy++) {
                P p = beside(table, side, dy);
                if (!stands(world, p)) continue;
                double d = distance(who, p);
                if (d < nearest) {
                    nearest = d;
                    best = freeze(p);
                }
            }
        }
        return best;
    }
}
