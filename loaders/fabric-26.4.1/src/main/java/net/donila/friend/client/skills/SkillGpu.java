package net.donila.friend.client.skills;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import static com.mojang.renderpearl.api.pipeline.BlendFactor.*;
import net.minecraft.client.renderer.pipeline.variant.GuiRenderPipelineVariant;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProviderMipped2d;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.client.gui.GuiPipeline;

final class SkillGpu {
    private SkillGpu() {}

    static final GuiPipeline ADD = GuiPipeline.of(new GuiRenderPipelineVariant("mcfriend_add", true,
        new ColorTargetState(new BlendFunction(ONE, ONE))));
    static final GuiPipeline MULTIPLY = GuiPipeline.of(new GuiRenderPipelineVariant("mcfriend_multiply", true,
        new ColorTargetState(new BlendFunction(DST_COLOR, ONE_MINUS_SRC_ALPHA, ZERO, ONE))));

    static void upload(Identifier texture, int width, int height, boolean smooth, Consumer<NativeImage> fill) {
        int levels = smooth ? 31 - Integer.numberOfLeadingZeros(Math.min(width, height)) : 0;
        Minecraft.getInstance().getTextureManager().registerProvider(texture, new TextureProviderMipped2d(levels) {
            @Override public TextureContents prepareState(ResourceManager resources, Identifier id) {
                NativeImage image = new NativeImage(width, height, true);
                fill.accept(image);
                return new TextureContents(image, new TextureMetadataSection(smooth, true, MipmapStrategy.MEAN, 1));
            }
        });
    }
}
