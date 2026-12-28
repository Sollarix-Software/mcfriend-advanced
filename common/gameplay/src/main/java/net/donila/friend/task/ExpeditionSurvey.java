package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

/** Inventory inspection and the local snapshot printed when the return route stalls. */
abstract class ExpeditionSurvey<W, P, E, T> {
    abstract int slots(BoryaEntity who);
    abstract T stack(BoryaEntity who, int i);
    abstract boolean edible(T s);
    abstract boolean golden(T s);
    abstract boolean enchanted(T s);
    abstract boolean regularGoldenCounts();
    abstract P feet(BoryaEntity who);
    abstract boolean grounded(BoryaEntity who);
    abstract String label(P p);
    abstract P offset(P p, int x, int y, int z);
    abstract String block(W w, P p);
    abstract boolean planned(OwnMine mine, P p);
    abstract Iterable<E> nearby(W world, BoryaEntity who, double r);
    abstract P position(E entity);
    abstract String type(E entity);
    abstract E vehicle(BoryaEntity who);

    static boolean ration(boolean food, boolean golden, boolean enchanted, boolean allowGolden) {
        return !enchanted && (golden ? allowGolden : food);
    }

    final boolean existsFood(BoryaEntity who) {
        for (int i = 0; i < slots(who); i++) {
            T item = stack(who, i);
            if (ration(edible(item), golden(item), enchanted(item), regularGoldenCounts())) return true;
        }
        return false;
    }

    String around(W world3, BoryaEntity who, OwnMine sh) {
        P ya = feet(who);
        StringBuilder with = new StringBuilder("ноги ").append(label(ya)).append(", на земле ").append(grounded(who));

        for (int dy = 2; dy >= -2; dy--) {
            with.append(" | y").append(dy > 0 ? "+" : "").append(dy).append(":");

            for (int dz = -1; dz <= 1; dz++) {
                with.append(dz == -1 ? " " : " / ");

                for (int dx = -1; dx <= 1; dx++) {
                    P toward = offset(ya, dx, dy, dz);
                    String name = block(world3, toward);
                    with.append(dx == -1 ? "" : " ").append(planned(sh, toward) ? "(С)" : "").append(name);
                }
            }
        }

        with.append(" | рядом:");
        int nearby = 0;

        for (E who2 : nearby(world3, who, 2.0)) {
            with.append(' ').append(type(who2)).append('@').append(label(position(who2)));
            if (++nearby >= 8) {
                break;
            }
        }

        if (nearby == 0) {
            with.append(" никого");
        }

        if (vehicle(who) != null) {
            with.append(" | сидит в ").append(type(vehicle(who)));
        }

        return with.toString();
    }
}
