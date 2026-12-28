package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.meter.Tiredness;
import net.donila.friend.skills.OpenSkills;

/** Shared entry into combat, including retreat cooldown and last-resort defence. */
abstract class CombatPlan<M> extends CombatTargets<BoryaEntity, M> implements Task {
    long withBeatIn = -1L;
    long notTakeTo = Long.MIN_VALUE / 2;
    double harder = Double.MAX_VALUE;
    boolean fromBehindBackN;
    long runBehindBackNWith = -1L;
    boolean toDeaths;

    abstract M whomGen(BoryaEntity who);
    abstract boolean canFight(BoryaEntity who, M mob);
    abstract void forgetsBroken();
    abstract void throwName(BoryaEntity who, M mob, boolean offFromHit);

    static boolean enabled(BoryaEntity who) {
        return (Fight.always || OpenSkills.fight()) && !Fight.disabled(who)
            && who.isAlive() && !who.perished() && !who.isSleeping() && !who.ordered()
            && who.burrowOpens().isEmpty();
    }

    @Override
    public final boolean claims(BoryaEntity who) {
        long now = gameTime(who);
        if (fromBehindBackN && !(who.tasks().current() instanceof Fight) && Fight.angryNo(who)) {
            fromBehindBackN = false;
            runBehindBackNWith = -1L;
            harder = Double.MAX_VALUE;
            forgetsBroken();
        }
        if (!fromBehindBackN && Foe.runTowardYou(who)) {
            fromBehindBackN = true;
            runBehindBackNWith = now;
        }
        if (runBehindBackNWith >= 0) {
            if (Foe.behindBackN(who)) {
                runBehindBackNWith = -1L;
                notTakeTo = now + 100;
            } else if (Foe.runTowardYou(who)) {
                notTakeTo = now + 100;
            } else if (now - runBehindBackNWith > 40) {
                runBehindBackNWith = -1L;
            }
        }

        boolean driven = Foe.driven(who);
        if (!enabled(who)) return false;
        if (!driven && (Tiredness.tired(who) || now < notTakeTo
            || who.inPathHome() && !Fight.onPrepHimOnTheWayThere(who))) return false;
        Task current = who.tasks().current();
        if (current instanceof Foe && ((Foe) current).sheltered()) return false;
        M mob = whomGen(who);
        if (mob == null) return false;
        if (driven) {
            McFriend.LOGGER.info("Боря: ни убежать, ни зарыться — дерусь до конца");
            toDeaths = true;
            return true;
        }
        boolean take = canFight(who, mob);
        if (!take && goals2 != null && now - withBeatIn <= 1) throwName(who, goals2, true);
        return take;
    }
}
