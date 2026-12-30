package net.donila.friend.client.mixin;

import net.donila.friend.module.impostor.ImpostorModule;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Intercepts the publication itself, including /publish and calls from other mods. */
@Mixin(IntegratedServer.class)
public abstract class ImpostorLanGuard {
    @Inject(method = "publishServer", at = @At("HEAD"), cancellable = true)
    private void mcfriend$privateWorld(CallbackInfoReturnable<Boolean> result) {
        if (ImpostorModule.locked((IntegratedServer) (Object) this)) result.setReturnValue(false);
    }
}
