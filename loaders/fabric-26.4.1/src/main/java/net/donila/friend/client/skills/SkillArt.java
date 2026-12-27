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
final class SkillArt implements AutoCloseable {
    static final ScopedValue<GuiGraphicsExtractor> FRAME = ScopedValue.newInstance();
    private static long serial;
    private static final GuiPipeline ADD = GuiPipeline.of(new GuiRenderPipelineVariant("mcfriend_add", true,
        new ColorTargetState(new BlendFunction(ONE, ONE))));
    private static final GuiPipeline MULTIPLY = GuiPipeline.of(new GuiRenderPipelineVariant("mcfriend_multiply", true,
        new ColorTargetState(new BlendFunction(DST_COLOR, ONE_MINUS_SRC_ALPHA, ZERO, ONE))));
    private final List<Identifier> my = new ArrayList<>();
    private final Map<String, SkillArt.Texture> texture3 = new HashMap<>();
    private final Map<String, SkillArt.Picture> picture3 = new HashMap<>();
    private static final double SCYTHE = Math.cos(0.17453292);
    private static final double SYNC = Math.sin(0.17453292);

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
                for (int y = 0; y < picture.h(); y++) {
                    for (int x = 0; x < picture.w(); x++) {
                        int pixel = pixels[y * picture.w() + x];
                        int a = ARGB.alpha(pixel);
                        int color = ARGB.color(a, ARGB.red(pixel) * a / 255, ARGB.green(pixel) * a / 255, ARGB.blue(pixel) * a / 255);
                        for (int j = 0; j < large; j++) {
                            for (int i = 0; i < large; i++) {
                                image.setPixel(floor + x * large + i, floor + y * large + j, color);
                            }
                        }
                    }
                }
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

    static SkillArt.Picture dimmer(SkillArt.Picture toward, double k, double grayness) {
        int[] p = new int[toward.p().length];

        for (int i = 0; i < p.length; i++) {
            int c = toward.p()[i];
            int r = c >> 16 & 0xFF;
            int g = c >> 8 & 0xFF;
            int b = c & 0xFF;
            double m = (r + g + b) / 3.0;
            p[i] = c & 0xFF000000 | (int)((r + (m - r) * grayness) * k) << 16 | (int)((g + (m - g) * grayness) * k) << 8 | (int)((b + (m - b) * grayness) * k);
        }

        return new SkillArt.Picture(toward.w(), toward.h(), p);
    }

    static SkillArt.Picture white2(SkillArt.Picture toward) {
        int[] p = new int[toward.p().length];

        for (int i = 0; i < p.length; i++) {
            p[i] = toward.p()[i] & 0xFF000000 | 16777215;
        }

        return new SkillArt.Picture(toward.w(), toward.h(), p);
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

    static int[] underReadyShine(SkillArt.Picture tr) {
        int[] out = new int[tr.w() * tr.h()];

        for (int i = 0; i < out.length; i++) {
            int c = tr.p()[i];
            int r = (int)(Math.pow((c >> 16 & 0xFF) * 0.75, 2.0) / 255.0);
            int g = (int)(Math.pow((c >> 8 & 0xFF) * 0.75, 2.0) / 255.0);
            int b = (int)(Math.pow((c) * 0.75, 2.0) / 255.0);
            out[i] = 0xFF000000 | r << 16 | g << 8 | b;
        }

        return out;
    }

    static void shine(int[] texture2, int T, boolean[] mask, float[] color2, long now, int[] out) {
        long l = now * 4L;
        double ox = -T * (l % 110000L / 110000.0);
        double oy = T * (l % 30000L / 30000.0);
        int j = 0;
        int i = 0;

        while (j < 32) {
            for (int k = 0; k < 32; i++) {
                if (!mask[i]) {
                    out[i] = 0;
                } else {
                    double px = (k + 0.5) / 2.0;
                    double py = (j + 0.5) / 2.0;
                    double u = SCYTHE * px - SYNC * py + ox - 0.5;
                    double v = SYNC * px + SCYTHE * py + oy - 0.5;
                    int u0 = (int)Math.floor(u);
                    int v0 = (int)Math.floor(v);
                    double fu = u - u0;
                    double fv = v - v0;
                    int x0 = Math.floorMod(u0, T);
                    int y0 = Math.floorMod(v0, T);
                    int x1 = (x0 + 1) % T;
                    int y1 = (y0 + 1) % T;
                    int[] toward = new int[3];
                    int c = 0;

                    for (int shift = 16; c < 3; shift -= 8) {
                        double a = texture2[y0 * T + x0] >> shift & 0xFF;
                        double b1 = texture2[y0 * T + x1] >> shift & 0xFF;
                        double c1 = texture2[y1 * T + x0] >> shift & 0xFF;
                        double d1 = texture2[y1 * T + x1] >> shift & 0xFF;
                        toward[c] = byteName((a * (1.0 - fu) + b1 * fu) * (1.0 - fv) + (c1 * (1.0 - fu) + d1 * fu) * fv);
                        c++;
                    }

                    if (color2 != null) {
                        double y = (toward[0] + toward[1] + toward[2]) / 3.0;

                        for (int cx = 0; cx < 3; cx++) {
                            toward[cx] = byteName(y * color2[cx]);
                        }
                    }

                    out[i] = 0xFF000000 | toward[0] << 16 | toward[1] << 8 | toward[2];
                }

                k++;
            }

            j++;
        }
    }

    private static int byteName(double v) {
        return (int)Math.max(0.0, Math.min(255.0, Math.rint(v)));
    }

    static SkillArt.Picture cracks(SkillArt.Picture icon, SkillArt.Picture stage) {
        int w = icon.w();
        int h = icon.h();
        int[] p = new int[w * h];

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = icon.p()[y * w + x];
                int a = c >>> 24;
                if (a != 0) {
                    int t = stage.p()[y * stage.h() / h * stage.w() + x * stage.w() / w];
                    double ta = (t >>> 24) / 255.0 * 0.9;
                    int r = (int)Math.round((t >> 16 & 0xFF) * ta + (c >> 16 & 0xFF) * (1.0 - ta));
                    int g = (int)Math.round((t >> 8 & 0xFF) * ta + (c >> 8 & 0xFF) * (1.0 - ta));
                    int b = (int)Math.round((t) * ta + (c) * (1.0 - ta));
                    p[y * w + x] = a << 24 | r << 16 | g << 8 | b;
                }
            }
        }

        return new SkillArt.Picture(w, h, p);
    }

    static SkillArt.Picture cracksCircle(SkillArt.Picture stage, SkillArt.Picture locket) {
        int w = locket.w();
        int h = locket.h();
        int[] p = new int[w * h];

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int t = stage.p()[y % stage.h() * stage.w() + x % stage.w()];
                int a = (t >>> 24) * (locket.p()[y * w + x] >>> 24) / 255;
                if (a != 0) {
                    int r = Math.min(255, 2 * (t >> 16 & 0xFF));
                    int g = Math.min(255, 2 * (t >> 8 & 0xFF));
                    int b = Math.min(255, 2 * (t));
                    p[y * w + x] = a << 24 | r << 16 | g << 8 | b;
                }
            }
        }

        return new SkillArt.Picture(w, h, p);
    }

    static SkillArt.Picture circle(int n) {
        int[] p = new int[n * n];
        double r = n / 2.0;

        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                double d = Math.hypot(x + 0.5 - r, y + 0.5 - r);
                double a = Math.max(0.0, Math.min(1.0, r - d + 0.5));
                p[y * n + x] = (int)Math.round(a * 255.0) << 24 | 16777215;
            }
        }

        return new SkillArt.Picture(n, n, p);
    }

    static boolean[] mask32(SkillArt.Picture toward) {
        boolean[] m = new boolean[1024];

        for (int j = 0; j < 32; j++) {
            for (int k = 0; k < 32; k++) {
                m[j * 32 + k] = toward.p()[j * toward.h() / 32 * toward.w() + k * toward.w() / 32] >>> 24 > 127;
            }
        }

        return m;
    }

    @ClientOnly
    record Picture(int w, int h, int[] p) {
    }

    @ClientOnly
    record Texture(Identifier id, float floor) {
    }
}
