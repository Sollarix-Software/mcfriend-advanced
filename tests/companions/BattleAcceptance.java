package net.donila.friend.task;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Deterministic threat memory and task lifetime checks without loading a world. */
public final class BattleAcceptance {
    private static void require(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }

    public static void verify() {
        require(Landing.visiblePoint(0.005, -1.0, true, () -> false), "observer at target");
        require(!Landing.visiblePoint(1.0, 0.5, true, () -> true)
            && Landing.visiblePoint(1.0, 0.5, false, () -> true), "narrow and wide fields of view");
        require(!Landing.visiblePoint(1.0, 1.0, false, () -> false), "opaque wall");
        require(Landing.visibleBody(2.0, height -> height == 1.0), "visible torso");
        require(HomeDefence.recentlyFighting(true, 100) && !HomeDefence.recentlyFighting(true, 101),
            "last attack deadline");
        require(HomeDefence.protects(4.0, 1.6, 2.0, height -> height >= 1)
            && !HomeDefence.protects(4.0, 1.6, 2.0, height -> height > 1), "cover must hide torso and eyes");
        require(BattleMoves.huntingPower(0, () -> { throw new AssertionError("unnecessary stock lookup"); }) == 1.0F,
            "ignore supplies without a threat");
        Set<Integer> home = new HashSet<>(Arrays.asList(0, 101, 202, 304, -100, 500));
        Set<Integer> connected = HomeDefence.connectedRoom(home, 0, Arrays.asList(-100, 100),
            (from, side, dy) -> from + side + dy);
        require(connected.equals(new HashSet<>(Arrays.asList(0, 101, 202, -100))),
            "connected room allows stairs, excludes high ledges and isolated cells");
        EscapeRoute.Ground<Integer> encode = (x, z) -> x * 100 + z;
        require(EscapeRoute.shoulder(-3, 0, 0, 0, 0, 1, encode) == -200, "nearer left shoulder");
        require(EscapeRoute.shoulder(3, 0, 0, 0, 0, 1, encode) == 200, "nearer right shoulder");
        require(EscapeRoute.shoulder(0, -4, 0, 0, 0, 0, encode) == -2, "stopped owner");

        Enemies enemies = new Enemies();
        UUID mob = new UUID(0L, 7L);
        enemies.now2 = 100L;
        enemies.saw.put(mob, 100L);
        enemies.noticed.put(mob, 100L);
        enemies.byKnow(mob, false);
        require(enemies.firstTime.get(mob) == 98L, "initial reaction offset");
        enemies.now2 = 300L;
        require(enemies.knowAtOnceNow(mob), "sight expires too early");
        enemies.now2++;
        require(!enemies.knowAtOnceNow(mob), "sight expires too late");
        enemies.listen.put(mob, 301L);
        require(enemies.knowAtOnceNow(mob), "hearing must revive awareness");
        enemies.now2 = 700L;
        enemies.forgets();
        require(enemies.noticed.containsKey(mob), "lost visual memory early");
        enemies.now2++;
        enemies.forgets();
        require(!enemies.noticed.containsKey(mob) && enemies.remembers(mob), "hearing outlives sight");
        require(enemies.firstTime.containsKey(mob), "reaction lost while still heard");
        enemies.now2 = 902L;
        enemies.forgets();
        require(!enemies.remembers(mob) && !enemies.firstTime.containsKey(mob), "stale enemy retained");

        require(EscapeRoute.saferSide(1.0, 0.9, 1.0) == 0, "avoid pointless detour");
        require(EscapeRoute.saferSide(1.0, 1.1, 1.1) == 1, "stable tie break");
        require(EscapeRoute.saferSide(1.0, 1.1, 1.2) == -1, "choose safer side");
        require(ThreatResponse.retryDelay(0) == 10 && ThreatResponse.retryDelay(2) == 40
            && ThreatResponse.retryDelay(4) == 80, "escape retries are bounded");

        Integer fallback = EscapeRoute.escapePoint(0.0, 0.0, 0.0, 10.0, 0,
            (x, z) -> x == 7 && z == 0 ? x : null, x -> x);
        require(fallback != null && fallback == 7, "shorter fallback when full escape radius is blocked");
        Integer shifted = EscapeRoute.escapePoint(0.0, 0.0, 0.0, 10.0, 1,
            (x, z) -> x == 10 && z == 0 ? x : null, x -> x);
        require(shifted == null, "avoid previously blocked escape direction");
        Integer cover = EscapeRoute.nearestCover(
            (x, z) -> z == 0 && (x == -8 || x == 2 || x == 1) ? x : null, x -> x != 1);
        require(cover != null && cover == 2, "nearest cover must block incoming arrows");

        Foe retreat = new Foe();
        retreat.onPrepStep(Retreat.Step.IN_BOX);
        require(retreat.sheltered(), "completed box must suppress combat");
        retreat.onPrepStep(Retreat.Step.AWAY);
        require(!retreat.sheltered(), "flight must allow combat");
        retreat.reset();
        require(retreat.done(null), "retreat initially active");
        retreat.onPrepStep(Retreat.Step.CONDUCT);
        retreat.tick2 = 17;
        retreat.trip = 4;
        require(retreat.conduct2() && !retreat.done(null), "escort state");
        retreat.reset();
        require(retreat.done(null) && !retreat.conduct2() && retreat.trip == -1 && retreat.tick2 == 0, "retreat reset");

        Fight fight = new Fight();
        fight.prepareMelee(91L);
        require(fight.readyIn == 103L && fight.leaving == 8, "melee cooldown");
        require(!BattleMoves.maySwitch(true, false, 99L) && BattleMoves.maySwitch(true, false, 100L), "normal target lock");
        require(!BattleMoves.maySwitch(true, true, 19L) && BattleMoves.maySwitch(true, true, 20L), "owner target lock");
        require(BattleMoves.maySwitch(false, false, 0L), "dead target lock");
        fight.myDamage.put(mob, 2.0F);
        fight.broken.add(mob);
        fight.beat = true;
        fight.creeperDashed = true;
        fight.forgets();
        require(!fight.beat && !fight.creeperDashed && fight.myDamage.isEmpty(), "clear last target");
        require(fight.broken.contains(mob), "lost multi-target history");
        fight.forgetsBroken();
        require(fight.broken.isEmpty(), "old battle history");
    }
}
