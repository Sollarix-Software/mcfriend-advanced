package net.donila.friend.client.mixin;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderPipelines.class)
public interface GuiPipelineAccess {
    @Accessor("GUI_TEXTURED_SNIPPET")
    static RenderPipeline.Snippet textured() { throw new AssertionError(); }
}
