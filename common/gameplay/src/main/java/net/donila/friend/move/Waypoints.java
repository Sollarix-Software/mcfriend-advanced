package net.donila.friend.move;

import java.util.ArrayList;
import java.util.List;

public interface Waypoints<P> {
    List<Move> moves();
    P origin(Move move);
    P destination(Move move);

    default P target(int index) { return destination(moves().get(index)); }

    default List<P> positions() {
        List<P> points = new ArrayList<>(moves().size() + 1);
        if (!moves().isEmpty()) points.add(origin(moves().get(0)));
        for (Move move : moves()) points.add(destination(move));
        return points;
    }
}
