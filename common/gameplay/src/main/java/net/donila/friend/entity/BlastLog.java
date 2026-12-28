package net.donila.friend.entity;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.donila.friend.home.HomeMemory;

/** One snapshot per explosion, taken before vanilla removes the blocks. */
public final class BlastLog<P, S> {
    public static final int SEARCH_RADIUS = 96;
    private List<BoryaEntity> builders;
    private final Map<P, S> before = new LinkedHashMap<>();

    public void capture(Iterable<P> affected, Function<P, S> stateAt, Predicate<S> air,
                        Function<P, List<BoryaEntity>> nearby, BiPredicate<HomeMemory.Home, P> inZone,
                        UnaryOperator<P> freeze) {
        for (P pos : affected) {
            S state = stateAt.apply(pos);
            if (air.test(state)) continue;
            if (builders == null) {
                builders = nearby.apply(pos);
                if (builders.isEmpty()) return;
            }
            for (BoryaEntity who : builders) {
                HomeMemory.Home home = who.home().home();
                if (home != null && inZone.test(home, pos)) {
                    before.put(freeze.apply(pos), state);
                    break;
                }
            }
        }
    }

    public void record(BiConsumer<BoryaEntity, Map<P, S>> repair) {
        if (before.isEmpty()) return;
        for (BoryaEntity who : builders) {
            if (who.isAlive()) repair.accept(who, before);
        }
    }
}
