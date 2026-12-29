package net.donila.friend.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.donila.friend.client.EntityDraw;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After the renderer has submitted entities, the world matrix is still active. */
@Mixin(LevelRenderer.class)
abstract class WorldDrawing {
    @Inject(method = "submitEntities", at = @At("TAIL"))
    private void mcfriend$afterEntities(PoseStack stack, LevelRenderState state, SubmitNodeCollector output,
                                        CallbackInfo callback) {
        EntityDraw.draw(stack);
    }
}
