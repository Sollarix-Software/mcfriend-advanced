package net.donila.friend.task;

import net.donila.friend.entity.ModEntities;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.TargetPredicate;
import net.minecraft.entity.ai.goal.FollowTargetGoal;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;

public final class TargetAcceptance {
    private static final class Probe extends FollowTargetGoal<PlayerEntity> {
        Probe(MobEntity mob, TargetPredicate rule) {
            super(mob, PlayerEntity.class, false);
            targetPredicate = rule;
        }

        LivingEntity choose() {
            findClosestTarget();
            return targetEntity;
        }
    }

    public static void check(ServerWorld world) {
        var player = world.getPlayers().get(0);
        var who = ModEntities.BORYA.create(world);
        var mob = EntityType.ZOMBIE.create(world);
        mob.setPosition(player.getX() + 6, player.getY(), player.getZ());
        who.setPosition(mob.getX() + 1, mob.getY(), mob.getZ());
        if (!world.spawnEntity(who)) throw new IllegalStateException("target fixture");
        try {
            var playerOnly = new TargetPredicate().includeInvulnerable().includeHidden()
                .setPredicate(entity -> ((PlayerEntity) entity).isAlive());
            if (new Probe(mob, playerOnly).choose() != player || Enemies.nearestOther(mob, player, playerOnly))
                throw new IllegalStateException("player-only predicate replaced the player");
            var normal = new TargetPredicate().includeInvulnerable().includeHidden();
            if (new Probe(mob, normal).choose() != who || !Enemies.nearestOther(mob, player, normal))
                throw new IllegalStateException("ordinary targeting stopped");
            var unrelated = new ClassCastException("unrelated selector error");
            var broken = new TargetPredicate().includeInvulnerable().includeHidden()
                .setPredicate(entity -> { throw unrelated; });
            try {
                Enemies.nearestOther(mob, player, broken);
                throw new IllegalStateException("unrelated selector failure was swallowed");
            } catch (ClassCastException expected) {
                if (expected != unrelated) throw expected;
            }
            System.out.println("CI_LEGACY_TARGET_OK playerOnly=player normal=borya");
        } finally {
            who.remove();
        }
    }
}
