package net.donila.friend.task;

import java.util.Optional;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Threat extends MobIntent<Entity, LivingEntity, Mob> {
    private static final Threat INTENT = new Threat();
    private Threat() {}

    public static boolean threat(Entity entity) { return entity instanceof Mob && INTENT.alert((Mob) entity); }
    public static boolean occupied(Mob mob) { return INTENT.busy(mob); }
    public static LivingEntity onPrepWhomGen(Mob mob) { return INTENT.target(mob); }

    boolean alive(Entity entity) { return entity.isAlive(); }
    boolean dangerous(Mob mob) { return IntegrationWorld.dangerous(mob); }
    LivingEntity direct(Mob mob) { return mob.getTarget(); }
    LivingEntity remembered(Mob mob) { return memory(mob.getBrain(), MemoryModuleType.ATTACK_TARGET).orElse(null); }
    boolean friendlyTarget(Entity entity) { return onPrepUs(entity); }

    boolean angryWithUs(Mob mob) {
        if (!(mob instanceof NeutralMob)) return false;
        NeutralMob neutral = (NeutralMob) mob;
        if (!neutral.isAngry()) return false;
        if (neutral.isAngryAtAllPlayers(mob.level())) return true;
        UUID onPrep = neutral.getPersistentAngerTarget();
        return onPrep != null && mob.level() instanceof ServerLevel && onPrepUs(((ServerLevel) mob.level()).getEntity(onPrep));
    }

    boolean ram(Mob mob, boolean checkVictim) {
        Optional<Vec3> target = memory(mob.getBrain(), MemoryModuleType.RAM_TARGET);
        return target.isPresent() && (!checkVictim || !mob.level().getEntities(mob,
            new AABB(target.get(), target.get()).inflate(2.0), Threat::onPrepUs).isEmpty());
    }

    private static <U> Optional<U> memory(Brain<?> brain, MemoryModuleType<U> which) {
        return brain.hasMemoryValue(which) ? brain.getMemory(which) : Optional.empty();
    }

    private static boolean onPrepUs(Entity who2) {
        return who2 instanceof Player || who2 instanceof BoryaEntity;
    }
}
