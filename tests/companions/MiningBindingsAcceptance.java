package net.donila.friend.task;

/** Boundary checks for physical thresholds used by the shared gameplay. */
public final class MiningBindingsAcceptance {
    private MiningBindingsAcceptance() {}

    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void verify() {
        require(BurrowSites.reached(0.45, 0.99, 0.0), "the edge of the shelter counts");
        require(!BurrowSites.reached(0.45, 0.0, 0.1) && !BurrowSites.reached(0, -1.0, 0),
            "do not seal a shelter from outside or from another level");
        require(VeinWork.belowFeet(4.01, 4) && !VeinWork.belowFeet(4.011, 4)
            && !VeinWork.belowFeet(Double.NaN, 4), "ignore open air and surfaces above the miner");
        require(ExpeditionSurvey.ration(true, false, false, false), "ordinary food counts");
        require(ExpeditionSurvey.ration(false, true, false, true)
            && !ExpeditionSurvey.ration(true, true, false, false)
            && !ExpeditionSurvey.ration(true, false, true, true), "retain each world's golden apple policy");
        require(MineFieldwork.entranceGround(true, true, false, true, true) == 2
            && MineFieldwork.entranceGround(true, true, false, false, true) == 0
            && MineFieldwork.entranceGround(true, true, true, false, false) == 1,
            "relaxed entrance search may accept gravel but never leaves");
        require(CaveSight.samples(0) == 1 && CaveSight.samples(1.0) == 5 && CaveSight.samples(1.01) == 6,
            "lava checks sample the target and each fifth of a block");
        require("наверху".equals(CaveSight.relative(3, 0, () -> false))
            && "внизу".equals(CaveSight.relative(-2, 0, () -> true))
            && "под ногами".equals(CaveSight.relative(-0.5, 4, () -> true))
            && "на полу".equals(CaveSight.relative(-0.5, 4.01, () -> true))
            && "на стене".equals(CaveSight.relative(-0.5, 4, () -> false)), "describe reachable ore faces");
    }
}
