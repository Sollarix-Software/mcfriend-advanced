package net.donila.friend.client.mixin;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.donila.friend.client.PreviewPass;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Vanilla entity render types resolve the output target at draw time in 1.21.5. */
@Mixin(Minecraft.class)
abstract class PreviewTarget {
    @Inject(method = "getMainRenderTarget", at = @At("HEAD"), cancellable = true)
    private void mcfriend$offscreen(CallbackInfoReturnable<RenderTarget> result) {
        RenderTarget current = PreviewPass.current();
        if (current != null) result.setReturnValue(current);
    }
}
