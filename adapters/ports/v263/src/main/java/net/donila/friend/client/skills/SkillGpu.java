package net.donila.friend.client.skills;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import static com.mojang.renderpearl.api.pipeline.BlendFactor.*;
import net.donila.friend.client.mixin.GuiPipelineAccess;
import net.minecraft.client.renderer.texture.DynamicTexture;

final class SkillGpu {
    private SkillGpu() {}

    static final RenderPipeline ADD = blend("add", new BlendFunction(ONE, ONE));
    static final RenderPipeline MULTIPLY = blend("multiply", new BlendFunction(DST_COLOR, ONE_MINUS_SRC_ALPHA, ZERO, ONE));

    private static RenderPipeline blend(String name, BlendFunction blend) {
        return RenderPipeline.builder(GuiPipelineAccess.textured())
            .withLocation(Identifier.fromNamespaceAndPath("mcfriend", "gui/" + name))
            .withColorTargetState(new ColorTargetState(blend)).build();
    }

    static void upload(Identifier texture, int width, int height, boolean smooth, Consumer<NativeImage> fill) {
        NativeImage image = new NativeImage(width, height, true);
        fill.accept(image);
        Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(texture::toString, image) {
            {
                sampler = RenderSystem.getSamplerCache().getClampToEdge(smooth ? FilterMode.LINEAR : FilterMode.NEAREST);
            }
        });
    }
}
