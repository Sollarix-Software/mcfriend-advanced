package net.donila.friend.mixin;

import net.donila.friend.task.Pastimes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Snowball.class)
abstract class PlaySnowball {
    @Inject(method = "onHitEntity", at = @At("HEAD"), cancellable = true)
    private void mcfriend$friendlyHit(EntityHitResult hit, CallbackInfo callback) {
        if (!((Object)this instanceof Snowball ball)) return;
        if (ball.level() instanceof ServerLevel && Pastimes.snowHit(ball.getOwner(), hit.getEntity())) callback.cancel();
    }
}
