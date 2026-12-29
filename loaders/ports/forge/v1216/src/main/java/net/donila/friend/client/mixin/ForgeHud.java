package net.donila.friend.client.mixin;

import net.donila.friend.forge.ForgeClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge 1.21.6 and 1.21.7 have no AddGuiOverlayLayersEvent. */
@Mixin(Gui.class)
abstract class ForgeHud {
    @Inject(method = "render", at = @At("TAIL"))
    private void mcfriend$afterHud(GuiGraphics graphics, DeltaTracker delta, CallbackInfo callback) {
        ForgeClient.renderHud(graphics, delta);
    }
}
