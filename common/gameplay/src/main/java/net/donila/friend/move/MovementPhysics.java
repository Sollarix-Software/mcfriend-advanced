package net.donila.friend.move;

/** Shared time, reach and movement costs used while exploring candidate routes. */
public abstract class MovementPhysics {
    MovementPhysics() {}

    public static final double NO_WAY = 1000000.0;
    public static final double MAX_FALL = 3.0;
    public static final int WATER_FALL = 16;
    public static final double JUMP_HEIGHT = 1.25;
    static final double SHAFT_DOOR = 40.0;
    static final int SHAFT_DEPTH = 4;
    public static final double PLACE_COST = 20.0;
    public static final double STEP_OUT_COST = 3.0;
    public static volatile boolean FLOW_ALONG_MOVE = true;
    public static volatile double SHARE_FLOW = 0.3333333333333333;
    public static volatile boolean WATER_REPAIRS = true;
    static final double SWEEP_SPEED = 0.07;
    static final double HALF_CELL = 0.5;
    static final double CLIMB_UP = 8.5034;
    static final double CLIMB_DOWN = 6.6667;
    static final double CLIMB_STEP = 6.0;
    static final int PILLAR_UP = 32;
    static final int PILLAR_DOWN = 48;
    static final int MAX_JUMP = 4;
    static final double LONGEST_JUMP = 4.8;
    public static final double AIR_WALK = 0.818;
    public static final double AIR_RUN = 1.1385;
    static final double TAKEOFF_EDGE = 0.7;
    static final double LAND_EDGE = 0.7;
    static final int LOOK_DOWN = 3;
    static final double JUMP_APEX = 1.2521;
    public static final double REACH = 3.2;
    static final double HEAD_SLACK = 0.0;
    static final double SHAKY_COST = 20.0;
    static final double NARROW_LAND = 20.0;
    static final double NARROW_STEP = 8.0;
    static final double RISK_LENGTH = 3.0;
    static final double RISK_DEPTH = 5.0;
    static final double DEADLY_DEPTH = 15.0;
    static final double RISK_COST = 40.0;
    static final double DEADLY_COST = 120.0;
    static final double FOOTHOLD = 0.1;
    static final double REACH_SLACK = 0.25;
    static final double OPEN_COST = 6.0;
    static final double SWIM_COST = 5.0;
    static final double WADE_COST = 8.77;
    static final double CURRENT = 2.23;
    static final double ACROSS = 2.94;
    static final double ALONG_ENOUGH = 0.5;
    static final double FEAR = 40.0;
    public static final double DETOUR = 30.0;
    public static final double UNDER_ONESELF_FAST = 30.0;
    static volatile double fear = FEAR;
    static volatile boolean fearOnEntry = true;
    static volatile double detour = DETOUR;
    static final double SWIM_UP = 8.43;
    static final double SWIM_DOWN = 5.5;
    static final double BANK_COST = 5.0;
    static final double BANK_LIP = 0.2;
    static final double BANK_TOP = 1.2;
    static final double UNDER_TRICKLE = 10.0;
    static final double WILD_TAX = 2.0;
    static final double MADE_TAX = 30.0;

    static double weaker(double multiplier) {
        return SHARE_FLOW >= 1.0 ? multiplier : 1.0 + (multiplier - 1.0) * SHARE_FLOW;
    }

    public static double jumpTicks(double rise) {
        return riseTicks(JUMP_APEX) + fallTicks(JUMP_APEX - rise);
    }

    static double airSteps(double ticks, double rise) {
        return rise > 0.0 ? ticks : Math.ceil(ticks);
    }

    public static double riseTicks(double blocks) {
        if (blocks <= 0.0) {
            return 0.0;
        }

        double left = blocks;

        for (int ticks = 1; ticks <= 20; ticks++) {
            double perTick = -3.92 + 4.34 * Math.pow(0.98, ticks - 1);
            if (perTick <= 0.0) {
                return ticks - 1;
            }

            if (left <= perTick) {
                return ticks - 1 + left / perTick;
            }

            left -= perTick;
        }

        return 20.0;
    }

    static double maxReach(double rise, Moves.Body body) {
        return rise > JUMP_HEIGHT ? 0.0 : airSpeed(body) * airSteps(jumpTicks(rise), rise)
            + TAKEOFF_EDGE + LAND_EDGE - REACH_SLACK;
    }

    public static double airSpeed(Moves.Body body) {
        return body.airKeep() / body.walkCost();
    }

    public static void setFear(double ticks) {
        fear = ticks;
    }

    public static void setFearOnEntry(boolean once) {
        fearOnEntry = once;
    }

    public static void setDetour(double blocks) {
        detour = blocks;
    }

    public static void resetFear() {
        fear = FEAR;
        fearOnEntry = true;
        detour = DETOUR;
    }

    public static double fallAfter(double ticks) {
        double sum = 0.0;
        int whole = (int)Math.floor(ticks);

        for (int t = 1; t <= whole && t < 200; t++) {
            sum += (Math.pow(0.98, t) - 1.0) * -3.92;
        }

        double rest = ticks - whole;
        if (rest > 0.0 && whole < 200) {
            sum += rest * (Math.pow(0.98, whole + 1) - 1.0) * -3.92;
        }

        return sum;
    }

    public static double fallTicks(double blocks) {
        if (blocks <= 0.0) {
            return 0.0;
        }

        double left = blocks;
        int ticks = 0;

        while (ticks < 200) {
            ticks++;
            double perTick = (Math.pow(0.98, ticks) - 1.0) * -3.92;
            if (left <= perTick) {
                return ticks - 1 + left / perTick;
            }

            left -= perTick;
        }

        return ticks;
    }
}
