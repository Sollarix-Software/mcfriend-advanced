package net.donila.friend.client.mixin;

import java.util.Optional;
import net.donila.friend.entity.CompanionBindings;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class WindowInterpolation {
    // The pre-26.3 entry point is final and has no onInterpolationStart callback.
    @Inject(method = "moveOrInterpolateTo(Ljava/util/Optional;Ljava/util/Optional;Ljava/util/Optional;)V", at = @At("HEAD"))
    private void mcfriend$beforeInterpolation(Optional<Vec3> position, Optional<Float> yaw,
                                              Optional<Float> pitch, CallbackInfo callback) {
        if ((Object) this instanceof CompanionBindings companion) position.ifPresent(companion::snapBeforeInterpolation);
    }
}
