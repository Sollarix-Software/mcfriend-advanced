package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.NativeImage.Format;
import com.mojang.blaze3d.platform.TextureUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL30;

@ClientOnly
final class SkillArt extends SkillPixels implements AutoCloseable {
    private final List<Integer> my = new ArrayList<>();
    private final Map<String, SkillArt.Texture> texture3 = new HashMap<>();
    private final Map<String, SkillArt.Picture> picture3 = new HashMap<>();

    SkillArt.Picture picture2(ResourceLocation where) {
        String key = where.toString();
        if (this.picture3.containsKey(key)) {
            return this.picture3.get(key);
        }

        SkillArt.Picture toward = null;
        Optional<Resource> r = Minecraft.getInstance().getResourceManager().getResource(where);
        if (r.isPresent()) {
            try (InputStream in = r.get().open()) {
                NativeImage im = NativeImage.read(Format.RGBA, in);

                try {
                    int w = im.getWidth();
                    int h = im.getHeight();
                    int[] p = new int[w * h];

                    for (int y = 0; y < h; y++) {
                        for (int x = 0; x < w; x++) {
                            int c = im.getPixelRGBA(x, y);
                            p[y * w + x] = c & -16711936 | (c) << 16 | c >>> 16 & 0xFF;
                        }
                    }

                    toward = new SkillArt.Picture(w, h, p);
                } catch (Throwable var15) {
                    if (im != null) {
                        try {
                            im.close();
                        } catch (Throwable var14) {
                            var15.addSuppressed(var14);
                        }
                    }

                    throw var15;
                }

                if (im != null) {
                    im.close();
                }
            } catch (IOException trouble) {
                toward = null;
            }
        }

        this.picture3.put(key, toward);
        return toward;
    }

    SkillArt.Texture texture2(String key, SkillArt.Picture toward, int large, int floor, boolean smooth) {
        SkillArt.Texture tr = this.texture3.get(key);
        if (tr == null && toward != null) {
            tr = this.newName(toward, large, floor, smooth);
            this.texture3.put(key, tr);
        }

        return tr;
    }

    SkillArt.Texture newName(SkillArt.Picture toward, int large, int floor, boolean smooth) {
        int id = TextureUtil.generateTextureId();
        this.my.add(id);
        int w = toward.w() * large + 2 * floor;
        int h = toward.h() * large + 2 * floor;
        TextureUtil.prepareImage(id, smooth ? levelN(Math.min(w, h)) : 0, w, h);
        this.flood(id, toward, large, floor, smooth);
        return new SkillArt.Texture(id, (float)floor / (toward.w() * large));
    }

    private static int levelN(int n) {
        int k = 0;

        while (n >> k + 1 > 0) {
            k++;
        }

        return k;
    }

    void flood(SkillArt.Texture tr, SkillArt.Picture toward, int large, int floor, boolean smooth) {
        GlStateManager._bindTexture(tr.id());
        this.flood(tr.id(), toward, large, floor, smooth);
    }

    private void flood(int id, SkillArt.Picture toward, int large, int floor, boolean smooth) {
        int w = toward.w() * large + 2 * floor;
        int h = toward.h() * large + 2 * floor;
        NativeImage im = new NativeImage(w, h, true);

        try {
            upload(toward, large, floor, true, im::setPixelRGBA);
            im.upload(0, 0, 0, 0, 0, w, h, smooth, true, smooth, false);
        } catch (Throwable var20) {
            try {
                im.close();
            } catch (Throwable var19) {
                var20.addSuppressed(var19);
            }

            throw var20;
        }

        im.close();
        if (smooth) {
            GL30.glGenerateMipmap(3553);
        }
    }

    static void quad(Matrix4f m, SkillArt.Texture tr, float x0, float y0, float x1, float y1, float r, float g, float b, float a, boolean stackUp) {
        quad(m, tr, x0, y0, x1, y1, r, g, b, a, stackUp ? 1 : 0);
    }

    static void quadMultiply(Matrix4f m, SkillArt.Texture tr, float x0, float y0, float x1, float y1) {
        quad(m, tr, x0, y0, x1, y1, 1.0F, 1.0F, 1.0F, 1.0F, 2);
    }

    private static void quad(Matrix4f m, SkillArt.Texture tr, float x0, float y0, float x1, float y1, float r, float g, float b, float a, int mix) {
        float pX = (x1 - x0) * tr.floor();
        float pY = (y1 - y0) * tr.floor();
        x0 -= pX;
        x1 += pX;
        y0 -= pY;
        y1 += pY;
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, tr.id());
        RenderSystem.enableBlend();
        if (mix == 1) {
            RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE);
        } else if (mix == 2) {
            RenderSystem.blendFuncSeparate(SourceFactor.DST_COLOR, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE);
        } else {
            RenderSystem.blendFunc(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA);
        }

        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        bb.vertex(m, x0, y0, 0.0F).uv(0.0F, 0.0F).color(r, g, b, a).endVertex();
        bb.vertex(m, x0, y1, 0.0F).uv(0.0F, 1.0F).color(r, g, b, a).endVertex();
        bb.vertex(m, x1, y1, 0.0F).uv(1.0F, 1.0F).color(r, g, b, a).endVertex();
        bb.vertex(m, x1, y0, 0.0F).uv(1.0F, 0.0F).color(r, g, b, a).endVertex();
        BufferUploader.drawWithShader(bb.end());
        RenderSystem.defaultBlendFunc();
    }

    @Override
    public void close() {
        for (int id : this.my) {
            TextureUtil.releaseTextureId(id);
        }

        this.my.clear();
        this.texture3.clear();
        this.picture3.clear();
    }

    @ClientOnly
    record Picture(int w, int h, int[] p) {
    }

    @ClientOnly
    record Texture(int id, float floor) {
    }
}
