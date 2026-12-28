/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderEffect;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.texture.TextureUtil;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Matrix4f;
import org.lwjgl.opengl.GL30;

@ClientOnly
final class SkillArt extends SkillPixels implements AutoCloseable {
    private final List<Integer> my = new ArrayList<Integer>();
    private final Map<String, Texture> texture3 = new HashMap<String, Texture>();
    private final Map<String, Picture> picture3 = new HashMap<String, Picture>();

    SkillArt() {
    }

    Picture picture2(Identifier where) {
        String key = where.toString();
        if (this.picture3.containsKey(key)) {
            return this.picture3.get(key);
        }
        Picture toward = null;
        try {
            Resource r = MinecraftClient.getInstance().getResourceManager().getResource(where);
            if (r != null) {
                try (InputStream in = r.getInputStream();
                     NativeImage im = NativeImage.read((InputStream)in);){
                    int w = im.getWidth();
                    int h = im.getHeight();
                    int[] p = new int[w * h];
                    for (int y = 0; y < h; ++y) {
                        for (int x = 0; x < w; ++x) {
                            int c = im.getPixelColor(x, y);
                            p[y * w + x] = c & 0xFF00FF00 | (c & 0xFF) << 16 | c >>> 16 & 0xFF;
                        }
                    }
                    toward = new Picture(w, h, p);
                }
            }
        }
        catch (IOException trouble) {
            toward = null;
        }
        this.picture3.put(key, toward);
        return toward;
    }

    Texture texture2(String key, Picture toward, int large, int floor, boolean smooth) {
        Texture tr = this.texture3.get(key);
        if (tr == null && toward != null) {
            tr = this.newName(toward, large, floor, smooth);
            this.texture3.put(key, tr);
        }
        return tr;
    }

    Texture newName(Picture toward, int large, int floor, boolean smooth) {
        int id = TextureUtil.generateId();
        this.my.add(id);
        int w = toward.w() * large + 2 * floor;
        int h = toward.h() * large + 2 * floor;
        TextureUtil.allocate((int)id, (int)(smooth ? SkillArt.levelN(Math.min(w, h)) : 0), (int)w, (int)h);
        this.flood(id, toward, large, floor, smooth);
        return new Texture(id, (float)floor / (float)(toward.w() * large));
    }

    private static int levelN(int n) {
        int k = 0;
        while (n >> k + 1 > 0) {
            ++k;
        }
        return k;
    }

    void flood(Texture tr, Picture toward, int large, int floor, boolean smooth) {
        GlStateManager.bindTexture((int)tr.id());
        this.flood(tr.id(), toward, large, floor, smooth);
    }

    private void flood(int id, Picture toward, int large, int floor, boolean smooth) {
        int w = toward.w() * large + 2 * floor;
        int h = toward.h() * large + 2 * floor;
        try (NativeImage im = new NativeImage(w, h, true);){
            upload(toward, large, floor, true, im::setPixelColor);
            im.upload(0, 0, 0, 0, 0, w, h, smooth, true, smooth, false);
        }
        if (smooth) {
            GL30.glGenerateMipmap((int)3553);
        }
    }

    static void quad(Matrix4f m, Texture tr, float x0, float y0, float x1, float y1, float r, float g, float b, float a, boolean stackUp) {
        SkillArt.quad(m, tr, x0, y0, x1, y1, r, g, b, a, stackUp ? 1 : 0);
    }

    static void quadMultiply(Matrix4f m, Texture tr, float x0, float y0, float x1, float y1) {
        SkillArt.quad(m, tr, x0, y0, x1, y1, 1.0f, 1.0f, 1.0f, 1.0f, 2);
    }

    private static void quad(Matrix4f m, Texture tr, float x0, float y0, float x1, float y1, float r, float g, float b, float a, int mix) {
        float pX = (x1 - x0) * tr.floor();
        float pY = (y1 - y0) * tr.floor();
        x0 -= pX;
        x1 += pX;
        y0 -= pY;
        y1 += pY;
        RenderSystem.enableTexture();
        GlStateManager.bindTexture((int)tr.id());
        RenderSystem.enableBlend();
        if (mix == 1) {
            RenderSystem.blendFunc((GlStateManager.SrcFactor)GlStateManager.SrcFactor.ONE, (GlStateManager.DstFactor)GlStateManager.DstFactor.ONE);
        } else if (mix == 2) {
            RenderSystem.blendFuncSeparate((GlStateManager.SrcFactor)GlStateManager.SrcFactor.DST_COLOR, (GlStateManager.DstFactor)GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA, (GlStateManager.SrcFactor)GlStateManager.SrcFactor.ZERO, (GlStateManager.DstFactor)GlStateManager.DstFactor.ONE);
        } else {
            RenderSystem.blendFunc((GlStateManager.SrcFactor)GlStateManager.SrcFactor.ONE, (GlStateManager.DstFactor)GlStateManager.DstFactor.ONE_MINUS_SRC_ALPHA);
        }
        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(7, VertexFormats.POSITION_TEXTURE_COLOR);
        bb.vertex(m, x0, y0, 0.0f).texture(0.0f, 0.0f).color(r, g, b, a).next();
        bb.vertex(m, x0, y1, 0.0f).texture(0.0f, 1.0f).color(r, g, b, a).next();
        bb.vertex(m, x1, y1, 0.0f).texture(1.0f, 1.0f).color(r, g, b, a).next();
        bb.vertex(m, x1, y0, 0.0f).texture(1.0f, 0.0f).color(r, g, b, a).next();
        bb.end();
        BufferRenderer.draw(bb);
        RenderSystem.defaultBlendFunc();
    }

    static Identifier spriteTexture2(Identifier sprite) {
        return new Identifier(sprite.getNamespace(), "textures/gui/sprites/" + sprite.getPath() + ".png");
    }

    static void sprite(MatrixStack g, Identifier sprite, int x, int y, int w, int h) {
        Identifier tex = SkillArt.spriteTexture2(sprite);
        MinecraftClient mc = MinecraftClient.getInstance();
        AbstractTexture t = mc.getTextureManager().getTexture(tex);
        int tw = 256;
        int th = 256;
        if (t instanceof NativeImageBackedTexture) {
            NativeImage im = ((NativeImageBackedTexture)t).getImage();
            if (im != null) {
                tw = im.getWidth();
                th = im.getHeight();
            }
        }
        RenderSystem.enableTexture();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        mc.getTextureManager().bindTexture(tex);
        DrawableHelper.drawTexture(g, x, y, w, h, 0.0f, 0.0f, tw, th, tw, th);
    }

    static void lock(MatrixStack g, Identifier sprite, int x, int y, int u, int v) {
        Identifier tex = SkillArt.spriteTexture2(sprite);
        MinecraftClient mc = MinecraftClient.getInstance();
        RenderSystem.enableTexture();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        mc.getTextureManager().bindTexture(tex);
        DrawableHelper.drawTexture(g, x, y, 0, (float)u, (float)v, 2, 2, 10, 14);
    }

    private static ShaderEffect blur;

    static void blur(MinecraftClient mc, float delta) {
        try {
            if (blur == null) {
                blur = new ShaderEffect(mc.getTextureManager(), mc.getResourceManager(), mc.getFramebuffer(), new Identifier("shaders/post/blur.json"));
            }
            blur.setupDimensions(mc.getWindow().getFramebufferWidth(), mc.getWindow().getFramebufferHeight());
            blur.render(delta);
        }
        catch (Exception trouble) {
        }
    }

    @Override
    public void close() {
        for (int id : this.my) {
            TextureUtil.deleteId((int)id);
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

