package net.donila.friend.skills;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;

/** Progress in the currently active world or companion record. */
public final class FriendshipProgress {
    public static final String BRANCH = FriendshipRules.BRANCH;

    private FriendshipProgress() {
    }

    public static boolean unlocked() {
        return BoryaSkills.learned(FriendshipRules.UNLOCK);
    }

    public static boolean learned(String id) {
        return OpenSkills.opens(BRANCH, id);
    }

    public static int earned() {
        return Math.max(0, Math.min(FriendshipRules.MAX_POINTS, WorldSkills.get().earnedFriendship));
    }

    public static int points() {
        return Math.max(0, earned() - OpenSkills.opensInBranch(BRANCH));
    }

    public static float share() {
        int earned = earned();
        if (earned >= FriendshipRules.MAX_POINTS) {
            return 1.0F;
        }
        int need = FriendshipRules.xpNeededForNext(earned);
        if (need <= 0) {
            return 0.0F;
        }
        return Math.min(1.0F, WorldSkills.get().friendshipXp / (float) need);
    }

    public static boolean reachable(String id) {
        return FriendshipRules.reachable(id, learnedNodes(), unlocked());
    }

    public static synchronized boolean buy(String id) {
        if (points() <= 0 || !reachable(id)) {
            return false;
        }
        OpenSkills.opens2(BRANCH, id);
        return true;
    }

    private static boolean eligible(WorldSkills skills, long day, long now, String source) {
        return skills.earnedFriendship < FriendshipRules.MAX_POINTS
            && (skills.friendshipDay != day || skills.friendshipDayXp < FriendshipRules.DAILY_XP_CAP)
            && now >= skills.friendshipCooldowns.getOrDefault(source, 0L);
    }

    static void awardIf(long day, long now, int amount, String source, int cooldown, BooleanSupplier active) {
        // Keep world queries outside the lock. Recheck the limits when granting XP.
        if (eligible(WorldSkills.get(), day, now, source) && active.getAsBoolean()) {
            award(day, now, amount, source, cooldown);
        }
    }

    static synchronized boolean award(long day, long now, int amount, String source, int cooldown) {
        if (!unlocked() || amount <= 0 || cooldown < 0 || source == null || source.isEmpty()) return false;
        WorldSkills skills = WorldSkills.get();
        if (!eligible(skills, day, now, source)) return false;
        if (skills.friendshipDay != day) {
            skills.friendshipDay = day;
            skills.friendshipDayXp = 0;
        }
        int gained = FriendshipRules.applyDailyCap(skills.friendshipDayXp, amount);
        if (gained <= 0) {
            return false;
        }
        skills.friendshipDayXp += gained;
        skills.friendshipXp += gained;
        skills.friendshipCooldowns.put(source, now + cooldown);
        while (skills.earnedFriendship < FriendshipRules.MAX_POINTS
            && skills.friendshipXp >= FriendshipRules.xpNeededForNext(skills.earnedFriendship)) {
            skills.friendshipXp -= FriendshipRules.xpNeededForNext(skills.earnedFriendship);
            skills.earnedFriendship++;
        }
        if (skills.earnedFriendship >= FriendshipRules.MAX_POINTS) {
            skills.friendshipXp = 0;
        }
        skills.changed();
        return true;
    }

    static synchronized void grantNight(long day, long now) {
        WorldSkills skills = WorldSkills.get();
        if (skills.friendshipNightDay != day && award(day, now, FriendshipRules.XP_NIGHT, "night", 0)) {
            skills.friendshipNightDay = day;
            skills.changed();
        }
    }

    public static long lastGiftDay() {
        return WorldSkills.get().lastGiftDay;
    }

    public static boolean rareGiftReady() {
        return WorldSkills.get().rareGiftActiveTicks >= FriendshipRules.RARE_GIFT_ACTIVE_TICKS;
    }

    public static synchronized void recordGift(long day, boolean rare) {
        WorldSkills skills = WorldSkills.get();
        skills.lastGiftDay = day;
        if (rare) {
            skills.lastRareGiftDay = day;
            skills.rareGiftActiveTicks = 0;
        }
        skills.changed();
    }

    static Set<String> learnedNodes() {
        Set<String> learned = new HashSet<>();
        for (String id : FriendshipRules.NODES) {
            if (learned(id)) {
                learned.add(id);
            }
        }
        return learned;
    }
}
