package net.donila.friend.move;

/** Share the mining-speed model. Tool attributes and protected blocks are game-specific. */
public abstract class BreakCost {
    static final double IMPOSSIBLE = 1000000.0;

    static double cost(double hardness, double per) {
        if (hardness == 0.0) return 0.0;
        return hardness < 0.0 || per >= IMPOSSIBLE ? IMPOSSIBLE : hardness * per;
    }

    static double speedCost(double speed, double bonus, double haste, boolean grounded, boolean harvest) {
        if (speed > 1.0) speed += bonus;
        speed *= haste;
        if (!grounded) speed /= 5.0;
        return speed <= 0.0 ? IMPOSSIBLE : (harvest ? 30.0 : 100.0) / speed;
    }

    public static boolean bestForMines(boolean harvest, double cost, boolean selectedHarvest, double selectedCost) {
        return harvest != selectedHarvest ? harvest : cost < selectedCost;
    }
}
