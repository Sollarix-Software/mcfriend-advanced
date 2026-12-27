package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** Садится у костра, мурлычет и даёт мягкую регенерацию. */
final class CampRest implements Task {
    private Player owner;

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
        Player player = FriendshipOwner.owner(who);
        if (player == null || !(who.level() instanceof ServerLevel world)
            || !FriendshipProgress.active(FriendshipRules.CAMP_REST, who, player)
            || who.inFaint() || who.isSleeping() || who.fightHimNow()
            || player.hurtTime > 0 || player.isSprinting()
            || world.getGameTime() < who.friendshipState().campCooldownUntil) {
            return false;
        }
        boolean fire = FriendshipMind.nearLitCampfire(world, player.blockPosition(), 5);
        boolean eveningHome = who.byHome() && (world.isNight() || world.getDayTime() % 24000L > 12000L);
        if (!fire && !eveningHome) {
            return false;
        }
        if (player.getDeltaMovement().horizontalDistanceSqr() > 0.01 || who.distanceTo(player) > 8.0) {
            return false;
        }
        this.owner = player;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        who.friendshipState().campRestSince = who.level().getGameTime();
        who.friendshipState().campHealed = 0;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.owner == null || !(who.level() instanceof ServerLevel world)) {
            return;
        }
        if (this.owner.hurtTime > 0 || this.owner.isSprinting() || who.distanceTo(this.owner) > 6.0
            || (!FriendshipMind.nearLitCampfire(world, this.owner.blockPosition(), 6) && !who.byHome())) {
            this.owner = null;
            return;
        }
        who.getNavigation().moveTo(this.owner.getX() + 1.5, this.owner.getY(), this.owner.getZ(), 0.9);
        long now = world.getGameTime();
        if (now - who.friendshipState().campRestSince >= 100 && now % 20 == 0) {
            who.answer2(McFriend.id("friendship_purr"), this.owner);
            world.sendParticles(ParticleTypes.HEART, who.getX(), who.getY() + 1.0, who.getZ(), 1, 0.2, 0.2, 0.2, 0.0);
        }
        if (now - who.friendshipState().campRestSince >= 160 && now % 80 == 0 && who.friendshipState().campHealed < 10) {
            heal(this.owner);
            for (Player guest : world.players()) {
                if (guest != this.owner && guest.distanceTo(this.owner) <= 6.0 && !who.refusesHelp(guest)
                    && FriendshipMind.nearLitCampfire(world, guest.blockPosition(), 5)) {
                    heal(guest);
                }
            }
            who.friendshipState().campHealed++;
        }
        if (who.friendshipState().campHealed >= 10) {
            who.friendshipState().campCooldownUntil = now + 3600;
            this.owner = null;
        }
    }

    @Override
    public void end(BoryaEntity who) {
        this.owner = null;
    }

    @Override
    public boolean done(BoryaEntity who) {
        return this.owner == null;
    }

    private static void heal(Player player) {
        if (player.getHealth() < player.getMaxHealth()) {
            player.heal(0.5F);
        }
    }
}
