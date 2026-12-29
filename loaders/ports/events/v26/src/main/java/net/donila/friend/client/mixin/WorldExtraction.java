package net.donila.friend.client.mixin;

import net.donila.friend.client.LevelSubmits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class WorldExtraction {
    @Inject(method = "extract", at = @At("TAIL"))
    private void mcfriend$extract(CallbackInfo callback) {
        var game = Minecraft.getInstance();
        LevelSubmits.extract(game.level, game.gameRenderer.mainCamera(), game.levelRenderer,
                game.gameRenderer.gameRenderState().levelRenderState);
    }
}
