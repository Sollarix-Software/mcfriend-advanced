package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import static com.mojang.renderpearl.api.pipeline.BlendFactor.*;
import net.donila.friend.client.mixin.GuiStateAccess;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.pipeline.variant.GuiRenderPipelineVariant;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProviderMipped2d;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix4f;

@ClientOnly
final class SkillArt extends SkillPixels implements AutoCloseable {
    static final ScopedValue<GuiGraphicsExtractor> FRAME = ScopedValue.newInstance();
    private static long serial;
    private static final GuiPipeline ADD = GuiPipeline.of(new GuiRenderPipelineVariant("mcfriend_add", true,
        new ColorTargetState(new BlendFunction(ONE, ONE))));
    private static final GuiPipeline MULTIPLY = GuiPipeline.of(new GuiRenderPipelineVariant("mcfriend_multiply", true,
        new ColorTargetState(new BlendFunction(DST_COLOR, ONE_MINUS_SRC_ALPHA, ZERO, ONE))));
    private final List<Identifier> my = new ArrayList<>();
    private final Map<String, SkillArt.Texture> texture3 = new HashMap<>();
    private final Map<String, SkillArt.Picture> picture3 = new HashMap<>();

    SkillArt.Picture picture2(Identifier where) {
        String key = where.toString();
        if (this.picture3.containsKey(key)) {
            return this.picture3.get(key);
        }

        SkillArt.Picture toward = null;
        Optional<Resource> r = Minecraft.getInstance().getResourceManager().getResource(where);
        if (r.isPresent()) {
            try (InputStream in = r.get().open()) {
                NativeImage im = NativeImage.read(in);

                try {
                    int w = im.getWidth();
                    int h = im.getHeight();
                    int[] p = new int[w * h];

                    for (int y = 0; y < h; y++) {
                        for (int x = 0; x < w; x++) {
                            p[y * w + x] = im.getPixel(x, y);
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
        Identifier id = Identifier.fromNamespaceAndPath("mcfriend", "skills/dynamic/" + serial++);
        this.my.add(id);
        var texture = new Texture(id, (float)floor / (toward.w() * large));
        flood(texture, toward, large, floor, smooth);
        return texture;
    }

    void flood(Texture tr, Picture picture, int large, int floor, boolean smooth) {
        // Providers may be called later during reload. Keep a copy of the mutable shine buffer.
        int[] pixels = picture.p().clone();
        int width = picture.w() * large + 2 * floor;
        int height = picture.h() * large + 2 * floor;
        int levels = smooth ? 31 - Integer.numberOfLeadingZeros(Math.min(width, height)) : 0;
        Minecraft.getInstance().getTextureManager().registerProvider(tr.id(), new TextureProviderMipped2d(levels) {
            @Override public TextureContents prepareState(ResourceManager resources, Identifier id) {
                NativeImage image = new NativeImage(width, height, true);
                SkillPixels.upload(new Picture(picture.w(), picture.h(), pixels), large, floor, false, image::setPixel);
                return new TextureContents(image, new TextureMetadataSection(smooth, true, MipmapStrategy.MEAN, 1));
            }
        });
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
        var gui = FRAME.get();
        var pose = gui.pose();
        pose.pushMatrix();
        pose.set(m.m00(), m.m01(), m.m10(), m.m11(), m.m30(), m.m31());
        pose.translate(x0, y0);
        pose.scale(x1 - x0, y1 - y0);
        GuiPipeline pipeline = mix == 1 ? ADD : mix == 2 ? MULTIPLY : GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA;
        ((GuiStateAccess) (Object)gui).mcfriend$blit(pipeline, tr.id(), 0, 1, 0, 1, 0, 1, 0, 1,
            ARGB.colorFromFloat(a, r, g, b));
        pose.popMatrix();
    }

    @Override
    public void close() {
        for (Identifier id : this.my) {
            Minecraft.getInstance().getTextureManager().release(id);
        }

        this.my.clear();
        this.texture3.clear();
        this.picture3.clear();
    }

    @ClientOnly
    record Picture(int w, int h, int[] p) {
    }

    @ClientOnly
    record Texture(Identifier id, float floor) {
    }
}
