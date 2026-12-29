package net.donila.friend.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.donila.friend.client.LevelSubmits;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class WorldDrawing {
    @Inject(method = "submitEntities", at = @At("TAIL"))
    private void mcfriend$submit(PoseStack stack, LevelRenderState state, SubmitNodeCollector output,
                                 CallbackInfo callback) {
        LevelSubmits.draw(state, stack, output);
    }
}
