/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import java.util.Optional;
import java.util.UUID;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.brain.Brain;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.Angerable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;

public final class Threat extends MobIntent<Entity, LivingEntity, MobEntity> {
    private static final Threat INTENT = new Threat();
    private Threat() {}

    public static boolean threat(Entity entity) { return entity instanceof MobEntity && INTENT.alert((MobEntity) entity); }
    public static boolean occupied(MobEntity mob) { return INTENT.busy(mob); }
    public static LivingEntity onPrepWhomGen(MobEntity mob) { return INTENT.target(mob); }

    boolean alive(Entity entity) { return entity.isAlive(); }
    boolean dangerous(MobEntity mob) { return IntegrationWorld.dangerous(mob); }
    LivingEntity direct(MobEntity mob) { return mob.getTarget(); }
    LivingEntity remembered(MobEntity mob) { return memory(mob.getBrain(), MemoryModuleType.ATTACK_TARGET).orElse(null); }
    boolean friendlyTarget(Entity entity) { return onPrepUs(entity); }

    boolean angryWithUs(MobEntity mob) {
        if (!(mob instanceof Angerable)) return false;
        Angerable neutral = (Angerable) mob;
        if (!neutral.hasAngerTime()) return false;
        if (neutral.isUniversallyAngry(mob.getEntityWorld())) return true;
        UUID onPrep = neutral.getAngryAt();
        return onPrep != null && mob.getEntityWorld() instanceof ServerWorld && onPrepUs(((ServerWorld) mob.getEntityWorld()).getEntity(onPrep));
    }

    boolean ram(MobEntity mob, boolean checkVictim) {
        // RAM_TARGET is absent before goats were introduced.
        return false;
    }

    private static <U> Optional<U> memory(Brain<?> brain, MemoryModuleType<U> which) {
        return brain.hasMemoryModule(which) ? brain.getOptionalMemory(which) : Optional.empty();
    }

    private static boolean onPrepUs(Entity who2) {
        return who2 instanceof PlayerEntity || who2 instanceof BoryaEntity;
    }
}

