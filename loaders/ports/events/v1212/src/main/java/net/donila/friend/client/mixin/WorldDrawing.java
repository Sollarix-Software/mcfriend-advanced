package net.donila.friend.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.donila.friend.client.WorldDraw;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class WorldDrawing {
    @Inject(method = "renderEntities", at = @At("TAIL"))
    private void mcfriend$afterEntities(PoseStack stack, MultiBufferSource.BufferSource buffers, Camera camera,
                                        DeltaTracker tracker, List<?> entities, CallbackInfo callback) {
        WorldDraw.draw(stack, buffers, camera);
    }
}
