package net.donila.friend.move;

/** Common walkable surfaces, hazards and clearances. Native terrain adapters supply
 * the world, positions, states, directions, collision shapes and their boxes. */
abstract class TerrainRules<W, P, S, D, H, B> {
    static final int FALLING_STACK = 32;
    static final double SLIPPERY = 0.61;
    private static final double FULL = 0.99;
    private static final double SHALLOW = 0.4;
    private static final double SIDEWAYS = 0.05;
    private static final int CLIMB_COLUMN = 64;

    final boolean passable(W level, P pos) {
        return passable(level, pos, state(level, pos));
    }

    final boolean passable(W level, P pos, S state) {
        if (trap(state) || hazard(level, pos, state)) return false;
        if (air(state)) {
            return true;
        }
        if (climbable(state)) {
            return true;
        }
        if (burning(level, pos) || hurts(state)) {
            return false;
        }
        if (litCampfire(state)) {
            return false;
        }
        if (stonePlate(state) && tntBelow(level, pos)) {
            return false;
        }
        if (!wet(level, pos) && fluid(state)) {
            return false;
        }
        if (openableDoor(state)) {
            return true;
        }
        if (openableGate(state)) {
            return true;
        }
        return top(level, pos, state) < FULL;
    }

    final boolean fits(W level, P feet, double height) {
        return fits(level, feet, height, state(level, feet));
    }

    final boolean fits(W level, P feet, double height, S state) {
        if (litCampfire(state)) {
            return false;
        }
        return enters(level, feet, footHeight(level, feet, state) + height, state);
    }

    final boolean enters(W level, P feet, double head) {
        return enters(level, feet, head, state(level, feet));
    }

    final boolean enters(W level, P feet, double head, S feetState) {
        if (!passable(level, feet, feetState)) {
            return false;
        }
        int y = y(feet) + 1;
        while ((double)y < head) {
            P cell = vertical(feet, y - y(feet));
            S state = state(level, cell);
            if (hurts(state) || burning(level, cell) || hazard(level, cell, state)) {
                return false;
            }
            if (!wet(level, cell) && fluid(state)) {
                return false;
            }
            if (!openableDoor(state) && !climbable(state) && bottom(level, cell, state) < head - (double)y) {
                return false;
            }
            ++y;
        }
        return true;
    }

    final double footHeight(W level, P feet) {
        return footHeight(level, feet, state(level, feet));
    }

    final double footHeight(W level, P feet, S state) {
        double inside = top(level, feet, state);
        if (inside > 0.0 && inside < FULL) {
            return (double)y(feet) + inside;
        }
        double under = top(level, vertical(feet, -1));
        if (under > 1.0) {
            return (double)y(feet) + (under - 1.0);
        }
        return y(feet);
    }

    final boolean supported(W level, P feet) {
        return supported(level, feet, state(level, feet));
    }

    final boolean supported(W level, P feet, S state) {
        if (holds(level, feet, state) && top(level, feet, state) < FULL) {
            return !drowned(level, feet, state);
        }
        return holds(level, vertical(feet, -1)) && top(level, vertical(feet, -1)) >= FULL;
    }

    private boolean drowned(W level, P feet, S state) {
        P above = vertical(feet, 1);
        return wet(level, above) && 1.0 + waterHeight(level, above) - top(level, feet, state) > SHALLOW;
    }

    private boolean holds(W level, P pos) {
        return holds(level, pos, state(level, pos));
    }

    private boolean holds(W level, P pos, S state) {
        if (unknown(state) || hazard(level, pos, state)) {
            return false;
        }
        if (air(state) || hurts(state) || burns(state)) {
            return false;
        }
        if (!wet(level, pos) && fluid(state)) {
            return false;
        }
        if (climbable(state)) {
            return false;
        }
        return top(level, pos, state) > 0.0;
    }

    final boolean clearBand(W level, P column, double low, double high) {
        for (int y = (int)Math.floor(low); y <= (int)Math.floor(high); ++y) {
            if (!intrudes(level, vertical(column, y - y(column)), low, high)) continue;
            return false;
        }
        return true;
    }

    final boolean intrudes(W level, P cell, double low, double high) {
        S state = state(level, cell);
        if (trap(state) || hazard(level, cell, state)) return true;
        if (air(state)) {
            return false;
        }
        if (hurts(state) || burning(level, cell)) {
            return true;
        }
        if (!wet(level, cell) && fluid(state)) {
            return true;
        }
        if (climbable(state)) {
            return false;
        }
        return (double)y(cell) + bottom(level, cell, state) < high && (double)y(cell) + top(level, cell, state) > low;
    }

    final P footing(W level, P pos, double height) {
        for (int drop = 0; drop <= 2; ++drop) {
            P cell = vertical(pos, -drop);
            if (!standable(level, cell, height)) continue;
            return cell;
        }
        return pos;
    }

    final boolean standable(W level, P feet, double height) {
        return standable(level, feet, height, state(level, feet));
    }

    final boolean standable(W level, P feet, double height, S state) {
        if (climbable(state) && !hanging(level, feet)) {
            return fits(level, feet, height, state);
        }
        if (wet(state)) {
            if (painUnder(level, vertical(feet, -1))) {
                return false;
            }
            if (!wet(level, vertical(feet, 1))) {
                return fits(level, feet, height, state);
            }
            return Moves.WATER_REPAIRS && underTrickle(level, feet, state) && fits(level, feet, height, state);
        }
        return fits(level, feet, height, state) && supported(level, feet, state);
    }

    final boolean underTrickle(W level, P feet, S state) {
        if (!runningWater(state) || !runningAbove(level, vertical(feet, 1))) return false;
        P lower = vertical(feet, -1);
        S floor = state(level, lower);
        return !wet(floor) && holds(level, lower, floor) && top(level, lower, floor) >= FULL;
    }

    final boolean flowing(W level, P pos) {
        return horizontalSquared(level, pos) > SIDEWAYS * SIDEWAYS;
    }

    final boolean surface(W level, P pos) {
        return wet(level, pos) && !wet(level, vertical(pos, 1));
    }

    final boolean pocket(W level, P feet) {
        if (!(door(level, feet))) {
            return false;
        }
        if (wet(level, vertical(feet, 2))) {
            return true;
        }
        int around = 0;
        for (D side : horizontal()) {
            if (!wet(level, beside(feet, side))) continue;
            ++around;
        }
        return around >= 3;
    }

    final boolean leaky(W level, P pos, S state) {
        if (fragile(state)) {
            return true;
        }
        if (sides(level, pos)) {
            return true;
        }
        P up = vertical(pos, 1);
        for (int i = 0; i < FALLING_STACK && falling(state(level, up)); ++i) {
            if (sides(level, up)) {
                return true;
            }
            up = vertical(up, 1);
        }
        if (door(level, up)) {
            P top = vertical(up, 1);
            return sides(level, up) || sides(level, top) || leaks(level, vertical(top, 1), true);
        }
        return leaks(level, up, true);
    }

    private boolean sides(W level, P pos) {
        return leaks(level, shift(pos, 1, 0, 0), false) || leaks(level, shift(pos, -1, 0, 0), false)
            || leaks(level, shift(pos, 0, 0, 1), false) || leaks(level, shift(pos, 0, 0, -1), false);
    }

    private boolean leaks(W level, P pos, boolean above) {
        S state = state(level, pos);
        if (!above && falling(state) && fallsThrough(state(level, vertical(pos, -1)))) return true;
        return fluid(state) && (above || source(state) || dry(level, vertical(pos, -1)));
    }

    final boolean slippery(W level, P feet) {
        return friction(state(level, vertical(feet, -1))) > SLIPPERY;
    }

    final boolean climbTop(W level, P pos) {
        return climbSafe(level, pos) && !climbable(level, vertical(pos, 1));
    }

    final boolean climbFoot(W level, P pos) {
        return climbSafe(level, pos) && !climbable(level, vertical(pos, -1));
    }

    final boolean climbSafe(W level, P pos) {
        return climbable(level, pos) && !hanging(level, pos);
    }

    final boolean hanging(W level, P pos) {
        P foot = pos;
        for (int i = 0; i < CLIMB_COLUMN && climbable(level, vertical(foot, -1)); ++i) {
            foot = vertical(foot, -1);
        }
        for (int depth = 0; depth <= 3; ++depth) {
            P feet = vertical(foot, -depth);
            S state = state(level, feet);
            if (!wet(state) && !supported(level, feet, state)) continue;
            return false;
        }
        return true;
    }

    final P support(W level, P feet) {
        return holds(level, feet) ? feet : vertical(feet, -1);
    }

    final double edgeHeight(W level, P pos, D from) {
        S state = state(level, pos);
        if (air(state)) {
            return 0.0;
        }
        H shape = shape(state, level, pos);
        if (empty(shape)) {
            return 0.0;
        }
        double highest = 0.0;
        boolean reaches = false;
        for (B box : boxes(shape)) {
            if (!touches(box, from)) continue;
            reaches = true;
            highest = Math.max(highest, maxY(box));
        }
        return reaches ? highest : high(shape);
    }

    final double supportReach(W level, P pos, double ux, double uz, double top) {
        S state = state(level, pos);
        if (air(state)) {
            return 0.0;
        }
        H shape = shape(state, level, pos);
        if (empty(shape)) {
            return 0.0;
        }
        double furthest = 0.0;
        for (B box : boxes(shape)) {
            if (maxY(box) < top - 1.0E-4) continue;
            double x = (ux > 0.0 ? maxX(box) : minX(box)) - 0.5;
            double z = (uz > 0.0 ? maxZ(box) : minZ(box)) - 0.5;
            furthest = Math.max(furthest, x * ux + z * uz);
        }
        return furthest;
    }

    final double footingReach(W level, P feet, double ux, double uz) {
        P stands = support(level, feet);
        double top = footHeight(level, feet) - (double)y(stands);
        return supportReach(level, stands, ux, uz, top);
    }

    final double supportReach(W level, P pos, double ux, double uz) {
        S state = state(level, pos);
        if (air(state)) {
            return 0.0;
        }
        H shape = shape(state, level, pos);
        return empty(shape) ? 0.0 : supportReach(level, pos, ux, uz, high(shape));
    }

    private boolean touches(B box, D side) {
        double edge = 1.0E-4;
        if (dx(side) > 0) return maxX(box) >= 1.0 - edge;
        if (dx(side) < 0) return minX(box) <= edge;
        if (dz(side) > 0) return maxZ(box) >= 1.0 - edge;
        if (dz(side) < 0) return minZ(box) <= edge;
        return true;
    }

    final P mechPos(W level, P door, P from) {
        if (!door(level, door)) return null;
        P found = null;
        int best = 3;
        for (int dy = 0; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    P cell = shift(door, dx, dy, dz);
                    if (!onSide(cell, from)) continue;
                    int rank = rank(state(level, cell));
                    if (rank >= best || rank == 0 && !cell.equals(from)) continue;
                    best = rank;
                    found = cell;
                }
            }
        }
        return found;
    }

    private int rank(S state) {
        if (plate(state)) return 0;
        if (lever(state)) return 1;
        return button(state) ? 2 : 3;
    }

    final boolean tntBelow(W level, P plate) {
        for (int dy = 1; dy <= 3; ++dy) {
            for (int dx = -1; dx <= 1; ++dx) {
                for (int dz = -1; dz <= 1; ++dz) {
                    if (!tnt(state(level, shift(plate, dx, -dy, dz)))) continue;
                    return true;
                }
            }
        }
        return false;
    }

    private boolean onSide(P mech, P from) {
        int dy = y(mech) - y(from);
        return Math.abs(x(mech) - x(from)) <= 1 && Math.abs(z(mech) - z(from)) <= 1 && dy >= 0 && dy <= 1;
    }

    final boolean mechNear(W level, P door) {
        if (!door(level, door)) {
            return false;
        }
        for (int dy = 0; dy <= 1; ++dy) {
            for (int dx = -1; dx <= 1; ++dx) {
                for (int dz = -1; dz <= 1; ++dz) {
                    if (dx == 0 && dz == 0 || !mechanism(state(level, shift(door, dx, dy, dz)))) continue;
                    return true;
                }
            }
        }
        return false;
    }

    final boolean mechanism(S state) {
        return plate(state) || button(state) || lever(state);
    }

    final boolean doorBars(W level, P cell, D side, boolean entering, double width) {
        S state = state(level, cell);
        if (!doorBlock(state)) return false;
        H shape = shape(state, level, cell);
        if (empty(shape)) return false;
        double half = width / 2.0;
        if (maxSide(shape, side) <= 0.5 - half || minSide(shape, side) >= 0.5 + half) return false;
        boolean low = entering == forward(side);
        double from = low ? 0.0 : 0.5 - half;
        double to = low ? 0.5 + half : 1.0;
        return maxAlong(shape, side) > from && minAlong(shape, side) < to;
    }

    final boolean narrow(W level, P pos) {
        S state = state(level, pos);
        if (air(state)) {
            return false;
        }
        H shape = shape(state, level, pos);
        if (empty(shape)) {
            return false;
        }
        double wide = wide(shape);
        return Math.min(wide, depth(shape)) < 0.5;
    }

    final boolean uneven(W level, P pos) {
        S state = state(level, pos);
        if (air(state)) {
            return false;
        }
        H shape = shape(state, level, pos);
        if (empty(shape)) {
            return false;
        }
        double high = high(shape);
        for (B part : boxes(shape)) {
            if (!(maxY(part) < high - 1.0E-6)) continue;
            return true;
        }
        return false;
    }

    final boolean wounded(W level, P cell) {
        S state = state(level, cell);
        if (trap(state) || hazard(level, cell, state)) return true;
        return !air(state) && (hurts(state) || burning(level, cell));
    }

    final boolean painIn(W level, P cell) {
        if (burning(level, cell)) return true;
        S state = state(level, cell);
        return hazard(level, cell, state) || contactDanger(state);
    }

    final boolean painUnder(W level, P under) {
        if (burning(level, under)) return true;
        S state = state(level, under);
        return hazard(level, under, state) || floorDanger(state);
    }

    final boolean painStands(W level, P feet) {
        return painIn(level, feet) || painIn(level, vertical(feet, 1)) || painUnder(level, vertical(feet, -1));
    }

    final boolean byThorns(W level, P feet) {
        if (painStands(level, feet)) {
            return true;
        }
        for (int dx = -1; dx <= 1; ++dx) {
            for (int dz = -1; dz <= 1; ++dz) {
                if (dx != 0 || dz != 0) {
                    P near = shift(feet, dx, 0, dz);
                    if (painIn(level, near) || painIn(level, vertical(near, 1))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    abstract S state(W level, P pos);
    abstract int x(P p);
    abstract int y(P p);
    abstract int z(P p);
    abstract P shift(P p, int dx, int dy, int dz);
    abstract P vertical(P p, int dy);
    abstract P beside(P p, D side);
    abstract Iterable<D> horizontal();
    abstract boolean air(S state);
    abstract boolean trap(S state);
    abstract boolean hazard(W level, P pos, S state);
    abstract boolean stonePlate(S state);
    abstract boolean fluid(S state);
    abstract boolean dry(W level, P pos);
    abstract double waterHeight(W level, P pos);
    abstract boolean runningWater(S state);
    abstract boolean runningAbove(W level, P pos);
    abstract boolean source(S state);
    abstract boolean falling(S state);
    abstract boolean fallsThrough(S state);
    abstract boolean fragile(S state);
    abstract double friction(S state);
    abstract boolean lever(S state);
    abstract boolean button(S state);
    abstract boolean tnt(S state);
    abstract double horizontalSquared(W level, P pos);
    abstract H shape(S state, W level, P pos);
    abstract boolean empty(H shape);
    abstract double high(H shape);
    abstract double wide(H shape);
    abstract double depth(H shape);
    abstract Iterable<B> boxes(H shape);
    abstract double maxY(B part);
    abstract double maxX(B part);
    abstract double minX(B part);
    abstract double maxZ(B part);
    abstract double minZ(B part);
    abstract int dx(D side);
    abstract int dz(D side);
    abstract double minSide(H shape, D side);
    abstract double maxSide(H shape, D side);
    abstract double minAlong(H shape, D side);
    abstract double maxAlong(H shape, D side);
    abstract boolean forward(D side);
    abstract boolean litCampfire(S state);
    abstract boolean unknown(S state);
    abstract boolean wet(W level, P pos);
    abstract boolean wet(S state);
    abstract boolean burning(W level, P pos);
    abstract boolean natural(S state);
    abstract boolean climbable(W level, P pos);
    abstract boolean climbable(S state);
    abstract double top(W level, P pos);
    abstract double top(W level, P pos, S state);
    abstract double bottom(W level, P pos, S state);
    abstract boolean openableDoor(S state);
    final boolean door(W level, P pos) { return doorBlock(state(level, pos)); }
    abstract boolean doorBlock(S state);
    abstract boolean openableGate(S state);
    abstract boolean shutGate(W level, P pos);
    abstract boolean plate(S state);
    abstract P doorTwin(W level, P pos);
    abstract boolean shut(S state);
    abstract boolean hurts(S state);
    abstract boolean burns(S state);
    abstract boolean contactDanger(S state);
    abstract boolean floorDanger(S state);
}
