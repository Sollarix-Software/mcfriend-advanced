package net.donila.friend.mixin;

import net.donila.friend.task.Pastimes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.util.hit.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SnowballEntity.class)
abstract class PlaySnowball {
    @Inject(method = "onEntityHit", at = @At("HEAD"), cancellable = true)
    private void mcfriend$friendlyHit(EntityHitResult hit, CallbackInfo callback) {
        SnowballEntity ball = (SnowballEntity)(Object)this;
        if (ball.getEntityWorld() instanceof ServerWorld && Pastimes.snowHit(ball.getOwner(), hit.getEntity())) callback.cancel();
    }
}
