package net.donila.friend.fabric.mixin;

import net.donila.friend.fabric.FabricEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** Fabric 1.20.1 has no AFTER_DAMAGE. Observe the actual amount after armour and absorption. */
@Mixin(LivingEntity.class)
abstract class LivingDamage {
    @ModifyArgs(method = "actuallyHurt", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/damagesource/CombatTracker;recordDamage(Lnet/minecraft/world/damagesource/DamageSource;F)V"))
    private void mcfriend$damage(Args args, DamageSource source, float base) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (!entity.level().isClientSide) {
            FabricEvents.damaged(entity, source, base, args.get(1));
        }
    }
}
