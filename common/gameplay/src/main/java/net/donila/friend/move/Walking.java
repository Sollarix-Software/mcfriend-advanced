package net.donila.friend.move;

import java.util.function.Predicate;

public final class Walking {
    private Walking() {}

    public static double ticksPerBlock(double attribute) {
        return attribute < 1.0E-6 ? Double.MAX_VALUE : 1.0 / (2.158 * attribute * attribute);
    }

    public static boolean runsFrom(double straight) {
        return straight > 10;
    }

    public static boolean walkFits(Route route, double straight, Moves.Body walking) {
        return route != null && route.reached() && route.cost() <= straight * walking.walkCost() * 2;
    }

    /** Keep the run-up for jumps and drops, slow down on ice and complex terrain. */
    public static boolean hold(Route route, int step, Move move, Predicate<Move> icy) {
        Move next = step + 1 < route.size() ? route.move(step + 1) : null;
        return !leaps(move) && !leaps(next) && (tricky(move) || tricky(next) || icy.test(move) || icy.test(next));
    }

    /** Work that cannot be counted as a continuous underwater swim. */
    public static boolean needsAir(Move move) {
        switch (move.kind()) {
            case DIG: case BRIDGE: case PILLAR: case DRY_SHAFT: case DOOR:
                return true;
            default:
                return false;
        }
    }

    private static boolean leaps(Move move) {
        return move != null && (move.kind() == Move.Kind.JUMP || move.kind() == Move.Kind.DROP);
    }

    private static boolean tricky(Move move) {
        if (move == null) return false;
        switch (move.kind()) {
            case ASCEND: case DIG: case BRIDGE: case PILLAR: case STEP_OUT: case DRY_SHAFT:
                return true;
            default:
                return !move.breaks().isEmpty();
        }
    }
}
