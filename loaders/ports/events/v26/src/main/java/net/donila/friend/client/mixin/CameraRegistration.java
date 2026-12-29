package net.donila.friend.client.mixin;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.client.okno.BoryaCamera;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiRenderer.class)
abstract class CameraRegistration {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static List<PictureInPictureRenderer<?>> mcfriend$camera(List<PictureInPictureRenderer<?>> vanilla) {
        var renderers = new ArrayList<>(vanilla);
        renderers.add(BoryaCamera.renderer());
        return renderers;
    }
}
