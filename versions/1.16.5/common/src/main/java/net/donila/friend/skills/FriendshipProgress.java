package net.donila.friend.skills;

import java.util.HashSet;
import java.util.Set;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.player.PlayerEntity;

/** Очки и узлы ветки «Дружба». До #161 хранятся в общей записи мира. */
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

    public static boolean active(String id, BoryaEntity borya, PlayerEntity player) {
        return learned(id) && FriendshipOwner.perkFor(borya, player);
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

    public static synchronized boolean addXp(BoryaEntity who, PlayerEntity owner, int amount, String source, int cooldown) {
        if (who == null || owner == null || amount <= 0 || !(who.getEntityWorld() instanceof ServerWorld)) {
            return false;
        }
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        if (!unlocked() || !FriendshipOwner.isOwner(who, owner) || (who.refusesHelp(owner) && !"peace".equals(source))) {
            return false;
        }
        return award(world.getTimeOfDay() / FriendshipRules.DAY_TICKS, world.getTime(), amount, source, cooldown);
    }

    static synchronized boolean award(long day, long now, int amount, String source, int cooldown) {
        if (!unlocked() || amount <= 0 || cooldown < 0 || source == null || source.isEmpty()) return false;
        WorldSkills skills = WorldSkills.get();
        if (skills.earnedFriendship >= FriendshipRules.MAX_POINTS) return false;
        if (skills.friendshipDay != day) {
            skills.friendshipDay = day;
            skills.friendshipDayXp = 0;
        }
        Long last = skills.friendshipCooldowns.get(source);
        if (last != null && now < last) {
            return false;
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

    public static synchronized void grantNight(BoryaEntity who, PlayerEntity owner) {
        if (who == null || owner == null || !(who.getEntityWorld() instanceof ServerWorld)) {
            return;
        }
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        WorldSkills skills = WorldSkills.get();
        long day = world.getTimeOfDay() / FriendshipRules.DAY_TICKS;
        if (skills.friendshipNightDay == day) {
            return;
        }
        if (addXp(who, owner, FriendshipRules.XP_NIGHT, "night", 0)) {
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
