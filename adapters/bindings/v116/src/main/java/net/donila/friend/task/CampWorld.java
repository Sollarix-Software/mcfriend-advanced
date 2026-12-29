package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipProgress;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.entity.player.PlayerEntity;

final class CampWorld {
    static final int CHECK_INTERVAL = 20;
    PlayerEntity candidate;
    PlayerEntity owner;

    static boolean unlocked() { return FriendshipProgress.unlocked(); }
    static boolean moving(PlayerEntity player) { return Math.hypot(player.getVelocity().x, player.getVelocity().z) > 0.1; }
    static boolean fire(BoryaEntity who, PlayerEntity player, int radius) {
        return FriendshipMind.nearLitCampfire(Sleep.level(who), ErrandWorld.block(player), radius);
    }
    static boolean evening(BoryaEntity who) {
        return Sleep.level(who).isNight() || Sleep.level(who).getTimeOfDay() % 24000L > 12000L;
    }
    static java.util.List<? extends PlayerEntity> guests(BoryaEntity who) {
        return Sleep.level(who).getPlayers();
    }
    void approach(BoryaEntity who) {
        who.getNavigation().startMovingTo(owner.getX() + 1.5, owner.getY(), owner.getZ(), 0.9);
    }
    static void heart(BoryaEntity who) {
        Sleep.level(who).spawnParticles(ParticleTypes.HEART, who.getX(), who.getY() + 1.0, who.getZ(), 1, 0.2, 0.2, 0.2, 0.0);
    }

    boolean ownerEligible(BoryaEntity who) {
        return FriendshipOwner.perkFor(who, owner) && !moving(owner) && !who.fightHimNow();
    }
    static boolean homeRestContinues(BoryaEntity who) {
        return Sleep.level(who).getTimeOfDay() % 24000L > 12000L;
    }

    static void heal(PlayerEntity player) {
        if (player.getHealth() < player.getMaxHealth()) {
            player.heal(0.5F);
        }
    }
}
