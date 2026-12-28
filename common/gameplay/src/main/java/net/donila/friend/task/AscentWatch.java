package net.donila.friend.task;

import java.util.function.UnaryOperator;

/** Straight-stair progress counts landings, not the peak of a jump. */
final class AscentWatch {
    enum Progress { RESET, CONTINUE, TURN, ABANDON }
    enum Tool { NONE, WAIT, ASK, RESUMED }

    private int top;
    private int gained;
    private int last = -1;
    private int stalls;
    private long expedition = -1L;
    private boolean waiting;
    private boolean asked;

    void resume(boolean ascending) {
        last = -1;
        if (!ascending) stalls = 0;
    }

    Progress track(int tick, int y, boolean grounded) {
        boolean reset = last < 0 || tick < last || tick - last > 20;
        last = tick;
        if (reset || grounded && y > top) {
            top = y;
            gained = tick;
        }
        if (reset) return Progress.RESET;
        if (tick - gained <= 600) return Progress.CONTINUE;
        top = y;
        gained = tick;
        return ++stalls >= 3 ? Progress.ABANDON : Progress.TURN;
    }

    Tool tool(long trip, int tick, boolean pickaxe, boolean moving) {
        if (expedition != trip) {
            expedition = trip;
            waiting = asked = false;
        }
        if (pickaxe) {
            boolean resumed = waiting;
            waiting = asked = false;
            return resumed ? Tool.RESUMED : Tool.NONE;
        }
        if (moving) return Tool.NONE;
        waiting = true;
        return !asked && tick % 20 == 0 ? Tool.ASK : Tool.WAIT;
    }

    void asked() { asked = true; }

    static <D> D direction(D forward, int attempt, UnaryOperator<D> clockwise) {
        D right = clockwise.apply(forward);
        switch (attempt) {
            case 0: return forward;
            case 1: return right;
            case 2: return clockwise.apply(clockwise.apply(right));
            case 3: return clockwise.apply(right);
            default: throw new IllegalArgumentException("Invalid step attempt");
        }
    }
}
