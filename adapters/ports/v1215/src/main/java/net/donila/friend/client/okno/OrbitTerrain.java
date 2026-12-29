package net.donila.friend.client.okno;

import com.mojang.blaze3d.buffers.BufferType;
import com.mojang.blaze3d.buffers.BufferUsage;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderPass;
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
import org.joml.Matrix4f;

/** Keep the same sky lighting, cutaway, water fog and cap shader on all four passes. */
final class OrbitTerrain {
    private static final RenderPipeline SOLID = pipeline("solid", false, false, false);
    private static final RenderPipeline MASK = pipeline("mask", true, false, false);
    private static final RenderPipeline CAP = pipeline("cap", false, true, false);
    private static final RenderPipeline TRANSLUCENT = pipeline("translucent", false, false, true);
    private final Map<String, float[]> uniforms = new HashMap<>();

    private static RenderPipeline pipeline(String pass, boolean mask, boolean cap, boolean transparent) {
        var program = McFriend.id("core/okno_mir");
        var builder = RenderPipeline.builder().withLocation(McFriend.id("orbit/" + pass))
                .withVertexShader(program).withFragmentShader(program)
                .withSampler("Sampler0").withSampler("MaskSampler")
                .withUniform("ModelViewMat", UniformType.MATRIX4X4)
                .withUniform("ProjMat", UniformType.MATRIX4X4)
                .withUniform("MaskSize", UniformType.VEC2)
                .withVertexFormat(DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS)
                .withDepthTestFunction(mask ? DepthTestFunction.NO_DEPTH_TEST : DepthTestFunction.LEQUAL_DEPTH_TEST)
                .withDepthWrite(!mask).withCull(!cap);
        for (String id : new String[]{"ChunkOffset", "SkyTint", "CutTo", "FogCenter"}) builder.withUniform(id, UniformType.VEC3);
        for (String id : new String[]{"ColorModulator", "CapTint", "FogTint"}) builder.withUniform(id, UniformType.VEC4);
        for (String id : new String[]{"AlphaCut", "Mode", "CutRadius", "CutEnd", "CutFeet", "FogFrom", "FogTo",
                "WaterFrom", "WaterTo", "SkyFactor", "Gamma", "Lift"}) builder.withUniform(id, UniformType.FLOAT);
        if (transparent) builder.withBlend(BlendFunction.TRANSLUCENT);
        return builder.build();
    }

    void set(String name, float... value) { uniforms.put(name, value); }

    RenderPass begin(RenderTarget target, GpuTexture atlas, GpuTexture sampler, Matrix4f view, Matrix4f projection, float mode, boolean transparent) {
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        var pass = target.getDepthTexture() == null
                ? encoder.createRenderPass(target.getColorTexture(), OptionalInt.empty())
                : encoder.createRenderPass(target.getColorTexture(), OptionalInt.empty(), target.getDepthTexture(), OptionalDouble.empty());
        try {
            pass.setPipeline(mode == 1F ? MASK : mode == 2F ? CAP : transparent ? TRANSLUCENT : SOLID);
            pass.bindSampler("Sampler0", atlas);
            pass.bindSampler("MaskSampler", sampler);
            pass.setUniform("ModelViewMat", view);
            pass.setUniform("ProjMat", projection);
            uniforms.forEach(pass::setUniform);
            return pass;
        } catch (RuntimeException | Error failure) {
            pass.close();
            throw failure;
        }
    }

    /** Sorted layers carry their own indices. The other layers share the device's sequential indices. */
    static final class Layer implements AutoCloseable {
        private final GpuBuffer vertices;
        private final GpuBuffer indices;
        private final MeshData.DrawState state;

        Layer(MeshData mesh) {
            try (mesh) {
                state = mesh.drawState();
                var device = RenderSystem.getDevice();
                vertices = device.createBuffer(() -> "McFriend terrain", BufferType.VERTICES, BufferUsage.STATIC_WRITE, mesh.vertexBuffer());
                try {
                    indices = mesh.indexBuffer() == null ? null :
                            device.createBuffer(() -> "McFriend sorting", BufferType.INDICES, BufferUsage.STATIC_WRITE, mesh.indexBuffer());
                } catch (RuntimeException | Error failure) {
                    vertices.close();
                    throw failure;
                }
            }
        }

        void draw(RenderPass pass, GpuBuffer sequential, VertexFormat.IndexType type, float x, float y, float z) {
            pass.setUniform("ChunkOffset", x, y, z);
            pass.setVertexBuffer(0, vertices);
            if (indices == null) pass.setIndexBuffer(sequential, type);
            else pass.setIndexBuffer(indices, state.indexType());
            pass.drawIndexed(0, state.indexCount());
        }

        int count() { return state.indexCount(); }

        @Override public void close() {
            if (indices != null) indices.close();
            vertices.close();
        }
    }
}
