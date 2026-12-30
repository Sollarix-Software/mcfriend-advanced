package net.donila.friend.task;

/** Deterministic guard, projectile and movement checks without a loaded world. */
public final class ThreatAcceptance {
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void verify() {
        require(KeepDistance.away(0, 0, 2, 0, -3, 0), "move away from a nearby offender");
        require(!KeepDistance.away(0, 0, 1, 0, 6, 0), "do not run through the offender");
        require(!KeepDistance.away(0, 0, 1, 0, -3, 0), "get clear of the approach radius");
        require(KeepDistance.away(0, 0, 0, 0, 0, 5), "separate from overlapping player");
        require(KeepDistance.headingAway(-2, 0, 2, 0, -3, 0)
                && !KeepDistance.headingAway(-2, 0, -4, 0, -3, 0), "stop if the player cuts in front");
        require(!ThreatWatch.behindPlayer(0, 0, 0, -3), "vertical gaze");
        require(!ThreatWatch.behindPlayer(0, 2, 0, 0), "coincident positions");
        require(!ThreatWatch.behindPlayer(0, 1, 3, 0), "lateral enemy");
        require(!ThreatWatch.behindPlayer(0, 1, 3, -0.5), "inside peripheral vision");
        require(ThreatWatch.behindPlayer(0, 1, 3, -0.6), "behind owner");
        require(!ThreatWatch.betweenGlances(19) && ThreatWatch.betweenGlances(20)
                && ThreatWatch.betweenGlances(99) && !ThreatWatch.betweenGlances(100), "guard cycle");

        require(!ThreatWatch.nearerTarget(9, 16) && ThreatWatch.nearerTarget(8, 16),
                "target switching requires more than one block");
        require(ThreatWatch.tags("", EnemyMemory.AXE, true).isEmpty()
                && ThreatWatch.tags(EnemyMemory.ZOMBIE, EnemyMemory.DROWNED, true)
                        .equals(new java.util.HashSet<>(java.util.Arrays.asList("зомби", "утопленник", "трезубец"))),
                "enemy dialogue tags");
        require(ThreatWatch.attackRange(true, false) == 15.0 && ThreatWatch.attackRange(false, true) == 8.0
                && ThreatWatch.attackRange(false, false) == 10.0, "weapon ranges");

        require(!CombatSession.incoming(0.25, 2) && !CombatSession.incoming(1, 0)
                && !CombatSession.incoming(1, -2) && CombatSession.incoming(0.26, 0.1), "incoming arrow");
        require(CombatSession.hasTimeToEscape(6, 1, 12), "already safe");
        require(CombatSession.hasTimeToEscape(2, 0.2F, 0)
                && !CombatSession.hasTimeToEscape(2, 0.2F, 12), "jump delay before explosion");
        require(!CombatSession.hasTimeToEscape(5, 1, 0), "late retreat");
        require(CombatSession.strikeDamage(8, true) == 12 && CombatSession.strikeDamage(8, false) == 8,
            "falling bonus applies once to the primary target");
        require(CombatSession.sweepDamage(8) == 4, "sweep uses half the original weapon damage");
        require(!CombatSession.strongEnough(50, 100) && CombatSession.strongEnough(51, 100),
            "golem target threshold");

        require(CombatSession.closingSpeed(3, 4, 3, 4) == 5
                && CombatSession.closingSpeed(3, 4, 4, -3) == 0
                && CombatSession.closingSpeed(3, 4, -3, -4) == -5
                && CombatSession.closingSpeed(0, 0, 1, 1) == 0, "relative approach");
        require(CombatSession.jumpDisplacement(2, -1) == 0
                && CombatSession.jumpDisplacement(2, 0.25) == 1.5
                && CombatSession.jumpDisplacement(2, 1) == 2, "predicted impact");
        require(CombatSession.huntStrength(10, 0) == 1 && CombatSession.huntStrength(15, 10) == 0.5F
                && CombatSession.huntStrength(1, 10) == 0 && CombatSession.huntStrength(30, 10) == 1,
                "relative strength bounds");
        System.out.println("CI_THREAT_OK");
    }
}
