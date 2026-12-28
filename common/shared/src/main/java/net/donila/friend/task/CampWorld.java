package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipMind;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;

final class CampWorld {
    static final int CHECK_INTERVAL = 0;
    Player candidate;
    Player owner;

    static boolean unlocked() { return true; }
    static boolean moving(Player player) { return player.getDeltaMovement().horizontalDistanceSqr() > 0.01; }
    static boolean fire(BoryaEntity who, Player player, int radius) {
        return FriendshipMind.nearLitCampfire(Sleep.level(who), ErrandWorld.block(player), radius);
    }
    static boolean evening(BoryaEntity who) {
        net.minecraft.server.level.ServerLevel world = Sleep.level(who);
        return world.isNight() || world.getDayTime() % 24000L > 12000L;
    }
    static java.util.List<? extends Player> guests(BoryaEntity who) {
        return Sleep.level(who).players();
    }
    void approach(BoryaEntity who) {
        who.getNavigation().moveTo(owner.getX() + 1.5, owner.getY(), owner.getZ(), 0.9);
    }
    static void heart(BoryaEntity who) {
        Sleep.level(who).sendParticles(ParticleTypes.HEART, who.getX(), who.getY() + 1.0, who.getZ(), 1, 0.2, 0.2, 0.2, 0.0);
    }

    boolean ownerEligible(BoryaEntity who) { return true; }
    static boolean homeRestContinues(BoryaEntity who) { return true; }

    static void heal(Player player) {
        if (player.getHealth() < player.getMaxHealth()) {
            player.heal(0.5F);
        }
    }
}
