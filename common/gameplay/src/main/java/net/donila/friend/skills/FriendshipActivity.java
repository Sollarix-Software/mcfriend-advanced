package net.donila.friend.skills;

import java.util.UUID;
import java.util.function.BooleanSupplier;

/** One transient walking counter per companion. Call only with its owner's skill record active. */
final class FriendshipActivity {
    private UUID walker;
    private double x, z, walked;

    void stop() {
        walker = null;
        walked = 0;
    }

    boolean walk(UUID owner, double nextX, double nextZ) {
        if (!owner.equals(walker)) stop();
        else {
            double step = Math.hypot(nextX - x, nextZ - z);
            if (step < 4) walked += step;
        }
        walker = owner;
        x = nextX;
        z = nextZ;
        if (walked < 120) return false;
        walked = 0;
        return true;
    }

    void tick(UUID owner, double ownerX, double ownerZ, long dayTime, long now, int entityId,
              double distance, boolean following, boolean home, boolean resting, boolean night,
              double speedSquared, BooleanSupplier campfire, BooleanSupplier fighting, BooleanSupplier chores) {
        long day = dayTime / FriendshipRules.DAY_TICKS;
        if (!following || distance >= 16) stop();
        else if (walk(owner, ownerX, ownerZ)) {
            FriendshipProgress.award(day, now, FriendshipRules.XP_WALK, "walk", FriendshipRules.CD_WALK);
        }
        if (night && distance <= 12 && (home || resting)) FriendshipProgress.grantNight(day, now);
        WorldSkills skills = WorldSkills.get();
        if (!home && FriendshipProgress.learned(FriendshipRules.WALK_GIFTS)) {
            skills.rareGiftActiveTicks++;
            if (skills.rareGiftActiveTicks % 20 == 0) skills.changed();
        }
        if ((now + entityId) % 20 != 0) return;
        if (distance <= 6 && speedSquared < 0.01 && now >= skills.friendshipCooldowns.getOrDefault("campfire", 0L)
                && campfire.getAsBoolean()) {
            FriendshipProgress.award(day, now, FriendshipRules.XP_CAMPFIRE, "campfire", FriendshipRules.CD_CAMPFIRE);
        }
        if (distance <= 16 && fighting.getAsBoolean()) {
            FriendshipProgress.award(day, now, FriendshipRules.XP_FIGHT, "fight", FriendshipRules.CD_FIGHT);
        }
        if (home && distance <= 16 && chores.getAsBoolean()) {
            FriendshipProgress.award(day, now, FriendshipRules.XP_CHORES, "chores", FriendshipRules.CD_CHORES);
        }
    }

    static boolean stayNearOwner(float health, float maxHealth, double distance, java.util.function.IntSupplier threats) {
        return distance <= 24 && health > maxHealth * 0.35F && threats.getAsInt() < 3;
    }

    static boolean canTreat(long now, long until, boolean refusing) {
        return refusing && now >= until && FriendshipProgress.learned(FriendshipRules.QUICK_RECONCILE);
    }
}
