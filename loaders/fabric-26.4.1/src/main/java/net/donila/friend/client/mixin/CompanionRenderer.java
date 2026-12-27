package net.donila.friend.client.mixin;

import java.util.Map;
import net.donila.friend.client.WalkerRenderState;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
abstract class CompanionRenderer {
    @Shadow private Map<EntityType<?>, EntityRenderer<?, ?>> renderers;

    // The slim model needs AvatarRenderState. Vanilla otherwise selects the player
    // renderer for every subclass and silently loses the face, scarf and speech.
    @Inject(method = "getRenderer(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;)Lnet/minecraft/client/renderer/entity/EntityRenderer;",
            at = @At("HEAD"), cancellable = true)
    private void mcfriend$renderer(EntityRenderState state, CallbackInfoReturnable<EntityRenderer<?, ?>> result) {
        if (state instanceof WalkerRenderState) result.setReturnValue(renderers.get(state.entityType));
    }
}
