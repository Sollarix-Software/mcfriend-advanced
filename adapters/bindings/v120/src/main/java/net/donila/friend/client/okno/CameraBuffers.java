package net.donila.friend.client.okno;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.joml.Matrix4f;

@ClientOnly
final class CameraBuffers {
    private CameraBuffers() {}

    // Retain the native builders across sessions: this API has no explicit free().
    private static BufferBuilder[] builders;

    static void allocate(List<RenderType> layer) {
        if (builders == null) {
            builders = new BufferBuilder[layer.size()];

            for (int i = 0; i < layer.size(); i++) {
                builders[i] = newBuilder(layer.get(i));
            }
        }
    }

    static void close() {
    }

    static void clear() {
        if (builders != null) {
            for (int i = 0; i < builders.length; i++) readyForNext(i);
        }
    }

    // Готовит построитель из пула к следующему begin(). После исключения он может остаться в состоянии building
    // (следующий begin() бросил бы "Already building!") или держать незагруженную партию. После обычной сборки он уже
    // завершён и освобождён, и discard() только сбрасывает позицию записи.
    private static void readyForNext(int i) {
        BufferBuilder builder = builders[i];
        if (builder.building()) {
            try {
                BufferBuilder.RenderedBuffer rest = builder.endOrDiscardIfEmpty();
                if (rest != null) {
                    rest.release();
                }
            } catch (RuntimeException e) {
                // Партию не удаётся даже завершить: бросаем этот построитель (его память теряется) и берём новый.
                builders[i] = newBuilder(RenderType.chunkBufferLayers().get(i));
                return;
            }
        }

        builder.discard();
    }

    private static BufferBuilder newBuilder(RenderType layer2) {
        // 1.20.1: BufferBuilder(int) выделяет ёмкость * 6 байт; / 6 даёт начальные RenderType.bufferSize() байт, как
        // ByteBufferBuilder в common/. Если секции нужно больше, построитель сам растёт.
        return new BufferBuilder(layer2.bufferSize() / 6);
    }

    static BufferBuilder begin(int i) {
        builders[i].begin(Mode.QUADS, DefaultVertexFormat.BLOCK);
        return builders[i];
    }

    static VertexBuffer upload(BufferBuilder builder, int index, VertexSorting sorting) {
        if (sorting != null) builder.setQuadSorting(sorting);
        BufferBuilder.RenderedBuffer grid = builder.endOrDiscardIfEmpty();
        if (grid == null) return null;
        VertexBuffer vb = new VertexBuffer(Usage.STATIC);
        vb.bind();
        vb.upload(grid);
        return vb;
    }

    static void push(Matrix4f kind) {
        PoseStack stack = RenderSystem.getModelViewStack();
        stack.pushPose();
        stack.setIdentity();
        stack.mulPoseMatrix(kind);
        RenderSystem.applyModelViewMatrix();
    }

    static void pop() {
        RenderSystem.getModelViewStack().popPose();
        RenderSystem.applyModelViewMatrix();
    }

    static void lighting(Matrix4f kind) {
        Lighting.setupLevel(kind);
    }

    static void particles(Minecraft game, Camera camera, float partial) {
        game.particleEngine.render(new PoseStack(), game.renderBuffers().bufferSource(), game.gameRenderer.lightTexture(), camera, partial);
    }

    static void defaults(Minecraft game, ShaderInstance sh, Matrix4f kind, Matrix4f projection) {
        installDefaults(sh, kind, projection, game.getWindow());
        sh.setSampler("Sampler0", game.getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS).getId());
    }

    private static void installDefaults(ShaderInstance sh, Matrix4f kind, Matrix4f projection, Window window) {
        for (int with = 0; with < 12; with++) {
            sh.setSampler("Sampler" + with, RenderSystem.getShaderTexture(with));
        }

        if (sh.MODEL_VIEW_MATRIX != null) {
            sh.MODEL_VIEW_MATRIX.set(kind);
        }

        if (sh.PROJECTION_MATRIX != null) {
            sh.PROJECTION_MATRIX.set(projection);
        }

        if (sh.INVERSE_VIEW_ROTATION_MATRIX != null) {
            sh.INVERSE_VIEW_ROTATION_MATRIX.set(RenderSystem.getInverseViewRotationMatrix());
        }

        if (sh.COLOR_MODULATOR != null) {
            sh.COLOR_MODULATOR.set(RenderSystem.getShaderColor());
        }

        if (sh.GLINT_ALPHA != null) {
            sh.GLINT_ALPHA.set(RenderSystem.getShaderGlintAlpha());
        }

        if (sh.FOG_START != null) {
            sh.FOG_START.set(RenderSystem.getShaderFogStart());
        }

        if (sh.FOG_END != null) {
            sh.FOG_END.set(RenderSystem.getShaderFogEnd());
        }

        if (sh.FOG_COLOR != null) {
            sh.FOG_COLOR.set(RenderSystem.getShaderFogColor());
        }

        if (sh.FOG_SHAPE != null) {
            sh.FOG_SHAPE.set(RenderSystem.getShaderFogShape().getIndex());
        }

        if (sh.TEXTURE_MATRIX != null) {
            sh.TEXTURE_MATRIX.set(RenderSystem.getTextureMatrix());
        }

        if (sh.GAME_TIME != null) {
            sh.GAME_TIME.set(RenderSystem.getShaderGameTime());
        }

        if (sh.SCREEN_SIZE != null) {
            sh.SCREEN_SIZE.set((float)window.getWidth(), (float)window.getHeight());
        }

        RenderSystem.setupShaderLights(sh);
    }

    static BufferBuilder weather(Tesselator tr) {
        BufferBuilder buffer = tr.getBuilder();
        buffer.begin(Mode.QUADS, DefaultVertexFormat.PARTICLE);
        return buffer;
    }

    static void vertex(BufferBuilder buffer, float x, float y, float z, float u, float v, float alpha, int light) {
        buffer.vertex(x, y, z).uv(u, v).color(1F, 1F, 1F, alpha).uv2(light).endVertex();
    }

    static void draw(BufferBuilder buffer) {
        BufferUploader.drawWithShader(buffer.end());
    }

    static void quad(Matrix4f m, float ax, float ay, float bx, float by) {
        BufferBuilder b = Tesselator.getInstance().getBuilder();
        b.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        b.vertex(m, ax, ay, 0.0F).uv(0.0F, 1.0F).endVertex();
        b.vertex(m, ax, by, 0.0F).uv(0.0F, 0.0F).endVertex();
        b.vertex(m, bx, by, 0.0F).uv(1.0F, 0.0F).endVertex();
        b.vertex(m, bx, ay, 0.0F).uv(1.0F, 1.0F).endVertex();
        BufferUploader.drawWithShader(b.end());
    }
}
