package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;

/** Combat tick. M and P are the version's mob and block position. */
abstract class CombatTactics<M, P> extends CombatPlan<M> {
    boolean ended;
    long drawstringWith;
    long readyIn;
    P whereTo;
    int leaving;
    long tookOutWith = -1L;
    long jumpIn = -1L;
    long withoutJumpTo = Long.MIN_VALUE / 2;

    abstract void updateThreats(BoryaEntity who, long now);
    abstract void victory(BoryaEntity who);
    abstract boolean canContinue(BoryaEntity who, M mob);
    abstract void withNew(BoryaEntity who, M mob);
    abstract boolean prepareAttack(BoryaEntity who, M mob, long now);
    abstract boolean grounded(BoryaEntity who);
    abstract double horizontal(BoryaEntity who, M mob);
    abstract boolean lineOfSight(BoryaEntity who, M mob);
    abstract boolean creeper(M mob);
    abstract boolean handleCreeper(BoryaEntity who, M mob, double far, long now);
    abstract boolean dodges(BoryaEntity who, M mob, long now);
    abstract boolean holdAhead(BoryaEntity who, M mob, long now);
    abstract boolean inCrowd(BoryaEntity who, M mob, double far, long now);
    abstract boolean grazes(BoryaEntity who, M mob, long now);
    abstract boolean inJump(BoryaEntity who, M mob, long now);
    abstract boolean jump(BoryaEntity who, M mob, long now);
    abstract void alongWillReach(BoryaEntity who, M mob, long now);
    abstract void hit(BoryaEntity who, M mob, long now, boolean falling);
    abstract boolean shield(BoryaEntity who, M mob, boolean projectile, boolean crossbowOnly);
    abstract void stepBack(BoryaEntity who, M mob);
    abstract boolean safeShot(BoryaEntity who, M mob, double far);
    abstract void putAwayBow(BoryaEntity who, M mob);
    abstract void draw(BoryaEntity who);
    abstract void shot(BoryaEntity who, M mob, long now);

    boolean integratedAttack(BoryaEntity who, M mob, long now) { return false; }
    double reach(BoryaEntity who, double base) { return base; }

    @Override
    public final void tick(BoryaEntity who) {
        if (ended) return;
        long now = gameTime(who);
        updateThreats(who, now);
        M mob = whomGen(who);
        if (mob == null) {
            victory(who);
            return;
        }
        if (!toDeaths && !canContinue(who, mob)) {
            throwName(who, mob, false);
            return;
        }
        if (mob != goals2) withNew(who, mob);
        if (jumpIn >= 0 && grounded(who) && now - jumpIn > 2) {
            jumpIn = -1L;
            withoutJumpTo = now + 20;
        }
        if (!prepareAttack(who, mob, now)) return;
        boolean airborne = jumpIn >= 0 && !grounded(who);
        double far = airborne ? horizontal(who, mob) : distance(who, mob);
        if (integratedAttack(who, mob, now) || bow(who, mob, far, now)) return;
        if (creeper(mob) && handleCreeper(who, mob, far, now)) return;
        if (dodges(who, mob, now) || holdAhead(who, mob, now) || inCrowd(who, mob, far, now)) return;

        boolean canJump = now >= readyIn - 6;
        if (far > reach(who, airborne ? 3.0 : 2.6) || !lineOfSight(who, mob)) {
            if (jumpIn < 0 && !creeper(mob) && canJump && lineOfSight(who, mob) && jump(who, mob, now)) return;
            alongWillReach(who, mob, now);
            return;
        }
        stopChase(who);
        if (grazes(who, mob, now)) return;
        if (shield(who, mob, true, true)) {
            who.liftsShield();
            return;
        }
        if (jumpIn >= 0 && inJump(who, mob, now) || canJump && jump(who, mob, now)) return;
        if (now >= readyIn) {
            who.lowerItShield();
            hit(who, mob, now, Fight.falls(who));
            return;
        }
        if (shield(who, mob, false, false)) who.liftsShield();
        else who.lowerItShield();
        if (leaving > 0) {
            leaving--;
            stepBack(who, mob);
        }
    }

    private void stopChase(BoryaEntity who) {
        tookOutWith = -1L;
        if (who.getRoute() != null && !who.getRoute().moves().isEmpty()) who.stop();
        whereTo = null;
    }

    private boolean bow(BoryaEntity who, M mob, double far, long now) {
        if (far < 5 || far > 16 || !safeShot(who, mob, far)) {
            putAwayBow(who, mob);
            return false;
        }
        who.gear().tookOutBow(who);
        stopChase(who);
        if (shield(who, mob, true, false)) {
            who.liftsShield();
            return true;
        }
        who.lowerItShield();
        if (!who.isUsingItem()) {
            if (now >= readyIn && !who.gear().bowOnlyTake(who)) {
                draw(who);
                drawstringWith = now;
            }
        } else if (now - drawstringWith >= 20) {
            shot(who, mob, now);
        }
        return true;
    }
}
