package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipEvents;
import net.donila.friend.skills.FriendshipRules;

/** Садится у костра, мурлычет и даёт мягкую регенерацию. */
final class CampRest implements Task {
    private static final double REST_DISTANCE = 6.0;
    private static final int FIRE_RADIUS = 5;
    private static final int MAX_HEALS = 10;
    private static final int COOLDOWN = 3600;
    private final CampWorld camp = new CampWorld();
    private int nextCheck;

    @Override
    public String name() {
        return "Отдых у костра";
    }

    @Override
    public int rank() {
        return 9;
    }

    @Override
    public boolean claims(BoryaEntity who) {
        if (!CampWorld.unlocked() || !ErrandWorld.server(who)) return false;
        camp.candidate = FriendshipOwner.owner(who);
        try {
            return canRest(who);
        } finally {
            camp.candidate = null;
        }
    }

    static boolean inRange(double distance) {
        return distance <= REST_DISTANCE;
    }

    private boolean canContinue(BoryaEntity who, long now) {
        if (!camp.ownerEligible(who) || who.keepsDistance(ErrandWorld.id(camp.owner))) return false;
        int interval = CampWorld.CHECK_INTERVAL;
        return interval > 0 && now % interval != 0
            || CampWorld.fire(who, camp.owner, FIRE_RADIUS + 1)
            || who.byHome() && CampWorld.homeRestContinues(who);
    }

    private boolean canRest(BoryaEntity who) {
        if (camp.candidate == null || !FriendshipEvents.active(FriendshipRules.CAMP_REST, who, camp.candidate)
                || who.keepsDistance(ErrandWorld.id(camp.candidate))
                || who.inFaint() || who.isSleeping() || who.fightHimNow()
                || camp.candidate.hurtTime > 0 || camp.candidate.isSprinting()
                || ErrandWorld.time(who) < who.friendshipState().campCooldownUntil) return false;
        int age = ErrandWorld.age(who);
        if (CampWorld.CHECK_INTERVAL > 0 && age < nextCheck) return false;
        if (CampWorld.moving(camp.candidate) || !inRange(who.distanceTo(camp.candidate))) return false;
        nextCheck = age + CampWorld.CHECK_INTERVAL;
        if (!CampWorld.fire(who, camp.candidate, FIRE_RADIUS) && !(who.byHome() && CampWorld.evening(who))) return false;
        camp.owner = camp.candidate;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        who.friendshipState().campRestSince = ErrandWorld.time(who);
        who.friendshipState().campHealed = 0;
    }

    static boolean healingTick(long elapsed, long now, int healed) {
        return elapsed >= 160 && now % 80 == 0 && healed < MAX_HEALS;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (camp.owner == null || !ErrandWorld.server(who)) return;
        long now = ErrandWorld.time(who);
        if (camp.owner.hurtTime > 0 || camp.owner.isSprinting() || !inRange(who.distanceTo(camp.owner))
                || !canContinue(who, now)) {
            end(who);
            return;
        }
        camp.approach(who);
        long elapsed = now - who.friendshipState().campRestSince;
        if (elapsed >= 100 && now % 20 == 0) {
            who.answer2(McFriend.id("friendship_purr"), camp.owner);
            CampWorld.heart(who);
        }
        if (healingTick(elapsed, now, who.friendshipState().campHealed)) {
            CampWorld.heal(camp.owner);
            CampWorld.guests(who).forEach(guest -> {
                if (guest != camp.owner && inRange(guest.distanceTo(camp.owner)) && !who.keepsDistance(ErrandWorld.id(guest))
                        && CampWorld.fire(who, guest, FIRE_RADIUS)) {
                    CampWorld.heal(guest);
                }
            });
            who.friendshipState().campHealed++;
        }
        if (who.friendshipState().campHealed >= MAX_HEALS) {
            who.friendshipState().campCooldownUntil = now + COOLDOWN;
            end(who);
        }
    }

    @Override
    public void end(BoryaEntity who) {
        camp.owner = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return camp.owner == null;
    }
}
