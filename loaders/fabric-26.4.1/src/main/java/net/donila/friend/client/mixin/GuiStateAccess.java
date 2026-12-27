package net.donila.friend.client.mixin;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(GuiGraphicsExtractor.class)
public interface GuiStateAccess {
    @Accessor("guiRenderState")
    GuiRenderState mcfriend$guiState();

    @org.spongepowered.asm.mixin.gen.Invoker("innerBlit")
    void mcfriend$blit(net.minecraft.client.gui.GuiPipeline pipeline, net.minecraft.resources.Identifier texture,
                       int left, int right, int top, int bottom, float u0, float u1, float v0, float v1, int color);
}
