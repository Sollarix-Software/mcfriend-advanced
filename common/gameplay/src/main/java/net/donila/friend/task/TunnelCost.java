package net.donila.friend.task;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.home.Placed;
import net.donila.friend.move.Heat;

/** Stairs pay for empty space. Passage search pays only for breaking blocks,
 * but cannot intersect a hostile route. Both must stay clear of heat. */
abstract class TunnelCost<W,P,C extends P,S,F> {
    abstract S state(W w,P p);
    abstract boolean dry(S s);
    abstract boolean lava(S s);
    abstract boolean magma(S s);
    abstract boolean empty(W w,P p,S s);
    abstract boolean harms(S s);
    abstract boolean natural(S s);
    abstract float hardness(W w,P p,S s);
    abstract boolean falling(S s);
    abstract boolean solid(W w,P p,S s);
    abstract boolean leaky(W w,P p,S s);
    abstract boolean placed(Placed placed,P p);
    abstract boolean own(OwnMine mine,P p);
    abstract boolean floor(OwnMine mine,P p);
    abstract boolean loaded(W w,P p);
    abstract int bottom(W w);
    abstract int top(W w);
    abstract C cell();
    abstract void set(C cell,int x,int y,int z);
    abstract void neighbor(C cell,P from,F d);
    abstract F[] directions();
    abstract int temperature(Heat heat,P p);
    abstract boolean ore(S s);
    abstract boolean skilled(S s);
    abstract boolean tools(BoryaEntity who,S s);
    abstract boolean occupied(HostileMove move,P p);

    int heatAfter(W world, Heat heat, P cell) {
        S s = state(world, cell);
        if (dry(s) && empty(world, cell, s)) return temperature(heat, cell);
        int best = 6;
        C neighbor = cell();
        for (F d : directions()) {
            neighbor(neighbor, cell, d);
            S with = state(world, neighbor);
            if (lava(with)) return 1;
            if (dry(with) && empty(world, neighbor, with)) best = Math.min(best, temperature(heat, neighbor) + 1);
        }
        return best;
    }

    boolean breaks(W world, BoryaEntity who, OwnMine mine, Placed your, P p, S s, boolean ownFloor) {
        if (hardness(world, p, s) < 0.0F || !ownFloor && floor(mine, p) || placed(your, p)
                || mine.notDig().contains(p) || leaky(world, p, s)) return false;
        return ore(s) ? skilled(s) && tools(who, s) : natural(s);
    }

    int cost(W world, BoryaEntity who, OwnMine mine, Placed your, P cell, List<HostileMove> avoid) {
        S s = state(world, cell);
        if (!dry(s)) return -1;
        if (empty(world, cell, s)) {
            if (harms(s)) return -1;
            if (avoid == null) return StairRoute.SLIPPED_UNDER;
            for (HostileMove move : avoid) if (occupied(move, cell)) return -1;
            return 0;
        }
        return breaks(world, who, mine, your, cell, s, avoid != null) ? 6 + (int)(hardness(world, cell, s) * 8.0F) : -1;
    }

    int passage(W world, BoryaEntity who, OwnMine mine, Placed your, C cell, int x, int y, int z, List<HostileMove> avoid) {
        set(cell, x, y, z);
        if (y - 1 <= bottom(world) || y + 2 >= top(world) || !loaded(world, cell)) return -1;
        return cost(world, who, mine, your, cell, avoid);
    }

    int floorCost(W world, OwnMine mine, C cell, int x, int y, int z) {
        set(cell, x, y - 1, z);
        S s = state(world, cell);
        if (!dry(s) || magma(s) || mine != null && own(mine, cell)) return -1;
        return solid(world, cell, s) ? 0 : empty(world, cell, s) ? StairRoute.SLIPPED_UNDER : -1;
    }

    boolean hot(W world, Heat heat, C cell, int x, int y, int z) {
        for (int yy = y; yy <= y + 1; yy++) {
            set(cell, x, yy, z);
            if (heatAfter(world, heat, cell) <= 3) return true;
        }
        return false;
    }

    int stairs(W world, BoryaEntity who, OwnMine mine, Placed your, Heat heat, C cell, int x, int y, int z, int height) {
        set(cell, x, y, z);
        if (y - 1 <= bottom(world) || !loaded(world, cell)) return -1;
        int price = 0;
        for (int yy = y + height - 1; yy >= y; yy--) {
            set(cell, x, yy, z);
            int next = cost(world, who, mine, your, cell, null);
            if (next < 0) return -1;
            price += next;
        }
        for (int i = 0; i < 12; i++) {
            set(cell, x, y + height + i, z);
            if (!falling(state(world, cell))) break;
            price += 18;
        }
        int floor = floorCost(world, mine, cell, x, y, z);
        return floor < 0 || hot(world, heat, cell, x, y, z) ? -1 : price + floor;
    }

    static int direction(int dx, int dz) {
        for (int d = 0; d < 4; d++) {
            if (dx == StairRoute.SIDES[d][0] && dz == StairRoute.SIDES[d][1]) return d;
        }
        return -1;
    }

    static <V> boolean accessible(int y, int ground, List<V> positions, java.util.function.ToDoubleFunction<V> squared,
                                  List<HostileMove> moves, int x, int z) {
        if (y < ground) return false;
        for (V p : positions) if (squared.applyAsDouble(p) < PassageSearch.OFF_FROM_ANGRY * PassageSearch.OFF_FROM_ANGRY) return false;
        for (HostileMove move : moves) if (move.toCell(x,y,z) < PassageSearch.OFF_FROM_MOVE) return false;
        return true;
    }
}
