package net.donila.friend.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import net.donila.friend.McFriend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.ResourceLocation;

/** An explicit target stack for the offscreen actor and orbit passes. */
public final class PreviewPass implements AutoCloseable {
    private static final ThreadLocal<RenderTarget> ACTIVE = new ThreadLocal<>();
    private final RenderTarget previous = ACTIVE.get();

    public PreviewPass(RenderTarget target) { ACTIVE.set(target); }

    public static RenderTarget current() { return ACTIVE.get(); }

    @Override public void close() {
        if (previous != null) ACTIVE.set(previous);
        else ACTIVE.remove();
    }

    public static void clear(RenderTarget target, int color) {
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        if (target.getDepthTexture() == null) encoder.clearColorTexture(target.getColorTexture(), color);
        else encoder.clearColorAndDepthTextures(target.getColorTexture(), color, target.getDepthTexture(), 1);
    }

    public static GpuTexture texture(ResourceLocation id) {
        return Minecraft.getInstance().getTextureManager().getTexture(id).getTexture();
    }

    private record Style(boolean colored, int mix) {}
    private static final Map<Style, RenderPipeline> QUADS = new HashMap<>();

    private static RenderPipeline pipeline(Style style) {
        String shader = style.colored ? "core/position_tex_color" : "core/position_tex";
        var blend = switch (style.mix) {
            case 1 -> new BlendFunction(SourceFactor.ONE, DestFactor.ONE);
            case 2 -> new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE);
            case 3 -> new BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
            case 4 -> new BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_COLOR, SourceFactor.ZERO, DestFactor.ONE);
            default -> BlendFunction.TRANSLUCENT;
        };
        return RenderPipeline.builder()
                .withLocation(McFriend.id("preview/" + shader + "_" + style.mix))
                .withVertexShader(shader).withFragmentShader(shader)
                .withVertexFormat(style.colored ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_TEX, VertexFormat.Mode.QUADS)
                .withUniform("ModelViewMat", UniformType.MATRIX4X4).withUniform("ProjMat", UniformType.MATRIX4X4)
                .withUniform("ColorModulator", UniformType.VEC4).withSampler("Sampler0")
                .withBlend(blend).withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).build();
    }

    private static RenderPipeline lines() {
        return RenderPipeline.builder().withLocation(McFriend.id("preview/lines"))
                .withVertexShader("core/rendertype_lines").withFragmentShader("core/rendertype_lines")
                .withVertexFormat(DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES)
                .withUniform("ModelViewMat", UniformType.MATRIX4X4).withUniform("ProjMat", UniformType.MATRIX4X4)
                .withUniform("ColorModulator", UniformType.VEC4).withUniform("FogShape", UniformType.INT)
                .withUniform("FogStart", UniformType.FLOAT).withUniform("FogEnd", UniformType.FLOAT)
                .withUniform("FogColor", UniformType.VEC4).withUniform("LineWidth", UniformType.FLOAT)
                .withUniform("ScreenSize", UniformType.VEC2).withBlend(BlendFunction.TRANSLUCENT)
                .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).build();
    }

    private static final RenderPipeline LINES = lines();
    private static int mix;
    public static void mix(int mode) { mix = mode; }

    static void draw(MeshData mesh) {
        int mode = mix;
        mix = 0;
        try (mesh) {
            var state = mesh.drawState();
            boolean lines = state.mode() == VertexFormat.Mode.LINES;
            boolean weather = state.format() == DefaultVertexFormat.PARTICLE;
            var target = Minecraft.getInstance().getMainRenderTarget();
            var vertices = state.format().uploadImmediateVertexBuffer(mesh.vertexBuffer());
            var indices = RenderSystem.getSequentialBuffer(state.mode());
            var indexBuffer = indices.getBuffer(state.indexCount());
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            try (var pass = encoder.createRenderPass(target.getColorTexture(), OptionalInt.empty(), target.getDepthTexture(), OptionalDouble.empty())) {
                pass.setPipeline(lines ? LINES : weather ? RenderPipelines.TRANSLUCENT_PARTICLE :
                        QUADS.computeIfAbsent(new Style(state.format() == DefaultVertexFormat.POSITION_TEX_COLOR, mode), PreviewPass::pipeline));
                if (!lines) pass.bindSampler("Sampler0", RenderSystem.getShaderTexture(0));
                if (weather) pass.bindSampler("Sampler2", RenderSystem.getShaderTexture(2));
                pass.setVertexBuffer(0, vertices);
                pass.setIndexBuffer(indexBuffer, indices.type());
                pass.drawIndexed(0, state.indexCount());
            }
        }
    }
}
