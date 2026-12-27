package net.donila.friend.task;

import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.skills.FriendshipMind;
import net.donila.friend.skills.FriendshipOwner;
import net.donila.friend.skills.FriendshipProgress;
import net.donila.friend.skills.FriendshipRules;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.player.PlayerEntity;

/** Садится у костра, мурлычет и даёт мягкую регенерацию. */
final class CampRest implements Task {
    private PlayerEntity owner;
    private int nextCheck;

    private static boolean moving(PlayerEntity player) {
        return Math.hypot(player.getVelocity().x, player.getVelocity().z) > 0.1;
    }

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
        if (!FriendshipProgress.unlocked()) return false;
        PlayerEntity player = FriendshipOwner.owner(who);
        if (player == null || !(who.getEntityWorld() instanceof ServerWorld)
            || !FriendshipProgress.active(FriendshipRules.CAMP_REST, who, player)
            || who.inFaint() || who.isSleeping() || who.fightHimNow()
            || player.hurtTime > 0 || player.isSprinting()
            || who.getEntityWorld().getTime() < who.friendshipState().campCooldownUntil) {
            return false;
        }
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        if (who.age < nextCheck || moving(player) || who.distanceTo(player) > 6.0) return false;
        nextCheck = who.age + 20;
        boolean fire = FriendshipMind.nearLitCampfire(world, player.getBlockPos(), 5);
        boolean eveningHome = who.byHome() && (world.isNight() || world.getTimeOfDay() % 24000L > 12000L);
        if (!fire && !eveningHome) {
            return false;
        }
        this.owner = player;
        return true;
    }

    @Override
    public void begin(BoryaEntity who) {
        who.friendshipState().campRestSince = who.getEntityWorld().getTime();
        who.friendshipState().campHealed = 0;
    }

    @Override
    public void tick(BoryaEntity who) {
        if (this.owner == null || !(who.getEntityWorld() instanceof ServerWorld)) {
            return;
        }
        ServerWorld world = (ServerWorld) who.getEntityWorld();
        if (!FriendshipOwner.perkFor(who, owner) || moving(owner) || who.fightHimNow() || this.owner.hurtTime > 0 || this.owner.isSprinting() || who.distanceTo(this.owner) > 6.0
            || (world.getTime() % 20 == 0 && !FriendshipMind.nearLitCampfire(world, this.owner.getBlockPos(), 6) && !(who.byHome() && world.getTimeOfDay() % 24000L > 12000L))) {
            this.owner = null;
            return;
        }
        who.getNavigation().startMovingTo(this.owner.getX() + 1.5, this.owner.getY(), this.owner.getZ(), 0.9);
        long now = world.getTime();
        if (now - who.friendshipState().campRestSince >= 100 && now % 20 == 0) {
            who.answer2(McFriend.id("friendship_purr"), this.owner);
            world.spawnParticles(ParticleTypes.HEART, who.getX(), who.getY() + 1.0, who.getZ(), 1, 0.2, 0.2, 0.2, 0.0);
        }
        if (now - who.friendshipState().campRestSince >= 160 && now % 80 == 0 && who.friendshipState().campHealed < 10) {
            heal(this.owner);
            for (PlayerEntity guest : world.getPlayers()) {
                if (guest != this.owner && guest.distanceTo(this.owner) <= 6.0 && !who.refusesHelp(guest)
                    && FriendshipMind.nearLitCampfire(world, guest.getBlockPos(), 5)) {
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

    private static void heal(PlayerEntity player) {
        if (player.getHealth() < player.getMaxHealth()) {
            player.heal(0.5F);
        }
    }
}
