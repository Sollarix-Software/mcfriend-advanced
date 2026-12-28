package net.donila.friend.okno;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.donila.friend.okno.BoryaWindowBeings.Being;

/** One ordered snapshot per companion per tick. The terrain mask is private to each viewer. */
abstract class NearbyScene<E> {
    static final double RANGE = 30.0;
    static final int LIMIT = 48;
    private final List<E> nearby;
    private final Map<E, Being> captured = new IdentityHashMap<>();
    private final Function<E, Being> capture;
    private final ToDoubleFunction<E> x, y, z;
    private BoryaWindowBeings previous;

    NearbyScene(List<E> nearby, Predicate<E> living, ToDoubleFunction<E> distance,
                Function<E, Being> capture, ToDoubleFunction<E> x, ToDoubleFunction<E> y, ToDoubleFunction<E> z) {
        this.nearby = nearby;
        this.capture = capture;
        this.x = x;
        this.y = y;
        this.z = z;
        nearby.sort(Comparator.<E>comparingInt(e -> living.test(e) ? 0 : 1).thenComparingDouble(distance));
    }

    final BoryaWindowBeings visibleTo(WorldAroundBorya.Sent viewer) {
        List<Being> visible = new ArrayList<>();
        for (E entity : nearby) {
            if (!WorldAroundBorya.sawBorya(viewer, x.applyAsDouble(entity), y.applyAsDouble(entity) + 0.1, z.applyAsDouble(entity))) continue;
            visible.add(captured.computeIfAbsent(entity, capture));
            if (visible.size() == LIMIT) break;
        }
        if (previous == null || !visible.equals(previous.who2())) previous = new BoryaWindowBeings(visible);
        return previous;
    }
}
