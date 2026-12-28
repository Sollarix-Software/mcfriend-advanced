package net.donila.friend.task;

/** Target priority and hysteresis, in server ticks. State belongs to one companion. */
public abstract class CombatTargets<B, M> {
    protected M goals2;
    protected boolean beat;
    protected long withoutGoalsWith = -1L;
    protected long shiftNGoalsIn = Long.MIN_VALUE / 2;

    protected abstract long gameTime(B who);
    protected abstract boolean valid(B who, M target);
    protected abstract double distance(B who, M target);
    protected abstract boolean engaged(M target);
    protected abstract boolean visible(B who, M target);
    protected abstract M threat(B who);
    protected abstract M homeAttacker(B who);
    protected abstract M ownerTarget(B who);
    protected M ping(B who) { return null; }

    private M local(B who) {
        M mob = threat(who);
        if (mob == null) return null;
        double range = distance(who, mob);
        return range <= 16 && (beat || range < 4 || visible(who, mob)) ? mob : null;
    }

    protected final M fightTarget(B who) {
        if (goals2 != null && valid(who, goals2) && distance(who, goals2) <= 40) {
            long now = gameTime(who);
            if (now - shiftNGoalsIn >= 20) {
                M closer = local(who);
                if (closer != null && closer != goals2 && distance(who, closer) < distance(who, goals2)) {
                    return closer;
                }
            }
            if (beat || engaged(goals2)) {
                withoutGoalsWith = -1L;
                return goals2;
            }
            if (withoutGoalsWith < 0) withoutGoalsWith = now;
            if (now - withoutGoalsWith <= 30) return goals2;
        }
        M mob = local(who);
        if (mob != null) return mob;
        M hit = homeAttacker(who);
        if (hit != null && distance(who, hit) <= 16) return hit;
        M marked = ping(who);
        return marked != null ? marked : ownerTarget(who);
    }
}
