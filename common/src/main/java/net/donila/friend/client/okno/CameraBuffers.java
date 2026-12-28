package net.donila.friend.client.okno;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexBuffer.Usage;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.blaze3d.vertex.VertexSorting;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

@ClientOnly
final class CameraBuffers {
    private CameraBuffers() {}

    private static ByteBufferBuilder[] buffers;

    static void allocate(List<RenderType> layer) {
        if (buffers == null) {
            buffers = new ByteBufferBuilder[layer.size()];

            for (int i = 0; i < layer.size(); i++) {
                buffers[i] = new ByteBufferBuilder(layer.get(i).bufferSize());
            }
        }
    }

    static void close() {
        if (buffers != null) {
            for (ByteBufferBuilder b : buffers) {
                b.close();
            }

            buffers = null;
        }
    }

    static void clear() {
        if (buffers != null) {
            for (ByteBufferBuilder buffer : buffers) buffer.clear();
        }
    }

    static BufferBuilder begin(int i) {
        return new BufferBuilder(buffers[i], Mode.QUADS, DefaultVertexFormat.BLOCK);
    }

    static VertexBuffer upload(BufferBuilder builder, int index, VertexSorting sorting) {
        MeshData grid = builder.build();
        if (grid == null) return null;
        if (sorting != null) grid.sortQuads(buffers[index], sorting);
        VertexBuffer vb = new VertexBuffer(Usage.STATIC);
        vb.bind();
        vb.upload(grid);
        return vb;
    }

    static void push(Matrix4f kind) {
        Matrix4fStack stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        stack.set(kind);
        RenderSystem.applyModelViewMatrix();
    }

    static void pop() {
        RenderSystem.getModelViewStack().popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    static void lighting(Matrix4f kind) {
        Lighting.setupLevel();
    }

    static void particles(Minecraft game, Camera camera, float partial) {
        net.donila.friend.platform.Platform.get().client().renderParticles(game, camera, partial);
    }

    static void defaults(Minecraft game, ShaderInstance sh, Matrix4f kind, Matrix4f projection) {
        sh.setDefaultUniforms(Mode.QUADS, kind, projection, game.getWindow());
    }

    static BufferBuilder weather(Tesselator tr) {
        return tr.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
    }

    static void vertex(BufferBuilder buffer, float x, float y, float z, float u, float v, float alpha, int light) {
        buffer.addVertex(x, y, z).setUv(u, v).setColor(1F, 1F, 1F, alpha).setLight(light);
    }

    static void draw(BufferBuilder buffer) {
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }

    static void quad(Matrix4f m, float ax, float ay, float bx, float by) {
        BufferBuilder b = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.addVertex(m, ax, ay, 0.0F).setUv(0.0F, 1.0F);
        b.addVertex(m, ax, by, 0.0F).setUv(0.0F, 0.0F);
        b.addVertex(m, bx, by, 0.0F).setUv(1.0F, 0.0F);
        b.addVertex(m, bx, ay, 0.0F).setUv(1.0F, 1.0F);
        BufferUploader.drawWithShader(b.buildOrThrow());
    }
}
