package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

/** The entity stays on a dry bank. Cast up to four clear blocks out into an already loaded pool. */
abstract class FishingGround<P> {
    final BoryaEntity cat;
    P bank, pool, center;
    private static final int[][] STEPS = {{1,0},{-1,0},{0,1},{0,-1}};

    FishingGround(BoryaEntity cat, P origin) { this.cat = cat; center = origin; }
    abstract boolean loaded(P pos);
    abstract boolean source(P pos);
    abstract boolean air(P pos);
    abstract String dimension();
    abstract P pos(int x, int y, int z);
    abstract P offset(P pos, int x, int y, int z);
    abstract P search(int radius, java.util.function.Predicate<P> test);
    abstract double range(P pos);

    final boolean lake(Angling skill) {
        if (!dimension().equals(skill.water)) return false;
        center = pos(skill.x, skill.y, skill.z);
        return loaded(center) && range(center) <= 64;
    }

    final boolean find(int radius, boolean wantTreasure) {
        bank = search(radius, p -> target(p, wantTreasure) != null);
        pool = bank == null ? null : target(bank, wantTreasure);
        return pool != null;
    }

    final boolean surface(P water) {
        return loaded(water) && source(water) && air(offset(water, 0, 1, 0));
    }

    private P target(P candidate, boolean deep) {
        for (int[] step : STEPS) {
            for (int r = 1; r <= 4; r++) {
                P water = offset(candidate, step[0] * r, -1, step[1] * r);
                if (!loaded(water) || !air(offset(water, 0, 1, 0))) break;
                if (r >= 2 && source(water) && (!deep || openWater(water))) return water;
            }
        }
        return null;
    }

    final boolean openWater(P water) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            P at = offset(water, x, 0, z);
            if (!surface(at) || !source(offset(at, 0, -1, 0)) || !air(offset(at, 0, 2, 0))) return false;
        }
        return true;
    }
}
