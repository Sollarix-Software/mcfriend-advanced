package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import net.donila.friend.client.skills.SkillArt.Picture;

/** ARGB source images. Conversion to the texture API's byte order happens only on upload. */
@ClientOnly
abstract class SkillPixels {
    private static final double SCYTHE = Math.cos(0.17453292);
    private static final double SYNC = Math.sin(0.17453292);

    interface Pixel { void put(int x, int y, int color); }

    static void upload(Picture source, int large, int floor, boolean abgr, Pixel target) {
        for (int y = 0; y < source.h(); y++) {
            for (int x = 0; x < source.w(); x++) {
                int c = source.p()[y * source.w() + x];
                int alpha = c >>> 24;
                if (alpha == 0) continue;
                int red = (c >> 16 & 255) * alpha / 255;
                int green = (c >> 8 & 255) * alpha / 255;
                int blue = (c & 255) * alpha / 255;
                int color = alpha << 24 | (abgr ? blue : red) << 16 | green << 8 | (abgr ? red : blue);
                for (int j = 0; j < large; j++) {
                    for (int i = 0; i < large; i++) target.put(floor + x * large + i, floor + y * large + j, color);
                }
            }
        }
    }

    static Picture dimmer(Picture toward, double k, double grayness) {
        int[] p = new int[toward.p().length];

        for (int i = 0; i < p.length; i++) {
            int c = toward.p()[i];
            int r = c >> 16 & 0xFF;
            int g = c >> 8 & 0xFF;
            int b = c & 0xFF;
            double m = (r + g + b) / 3.0;
            p[i] = c & 0xFF000000 | (int)((r + (m - r) * grayness) * k) << 16 | (int)((g + (m - g) * grayness) * k) << 8 | (int)((b + (m - b) * grayness) * k);
        }

        return new Picture(toward.w(), toward.h(), p);
    }

    static Picture white2(Picture toward) {
        int[] p = new int[toward.p().length];

        for (int i = 0; i < p.length; i++) {
            p[i] = toward.p()[i] & 0xFF000000 | 16777215;
        }

        return new Picture(toward.w(), toward.h(), p);
    }

    static int[] underReadyShine(Picture tr) {
        int[] out = new int[tr.w() * tr.h()];

        for (int i = 0; i < out.length; i++) {
            int c = tr.p()[i];
            int r = (int)(Math.pow((c >> 16 & 0xFF) * 0.75, 2.0) / 255.0);
            int g = (int)(Math.pow((c >> 8 & 0xFF) * 0.75, 2.0) / 255.0);
            int b = (int)(Math.pow((c & 0xFF) * 0.75, 2.0) / 255.0);
            out[i] = 0xFF000000 | r << 16 | g << 8 | b;
        }

        return out;
    }

    static void shine(int[] texture2, int T, boolean[] mask, float[] color2, long now, int[] out) {
        long l = now * 4L;
        double ox = -T * (l % 110000L / 110000.0);
        double oy = T * (l % 30000L / 30000.0);
        int[] toward = new int[3];
        int i = 0;

        for (int j = 0; j < 32; j++) {
            for (int k = 0; k < 32; k++, i++) {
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

            }

        }
    }

    private static int byteName(double v) {
        return (int)Math.max(0.0, Math.min(255.0, Math.rint(v)));
    }

    static Picture cracks(Picture icon, Picture stage) {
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
                    int b = (int)Math.round((t & 0xFF) * ta + (c & 0xFF) * (1.0 - ta));
                    p[y * w + x] = a << 24 | r << 16 | g << 8 | b;
                }
            }
        }

        return new Picture(w, h, p);
    }

    static Picture cracksCircle(Picture stage, Picture locket) {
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
                    int b = Math.min(255, 2 * (t & 0xFF));
                    p[y * w + x] = a << 24 | r << 16 | g << 8 | b;
                }
            }
        }

        return new Picture(w, h, p);
    }

    static Picture circle(int n) {
        int[] p = new int[n * n];
        double r = n / 2.0;

        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                double d = Math.hypot(x + 0.5 - r, y + 0.5 - r);
                double a = Math.max(0.0, Math.min(1.0, r - d + 0.5));
                p[y * n + x] = (int)Math.round(a * 255.0) << 24 | 16777215;
            }
        }

        return new Picture(n, n, p);
    }

    static boolean[] mask32(Picture toward) {
        boolean[] m = new boolean[1024];

        for (int j = 0; j < 32; j++) {
            for (int k = 0; k < 32; k++) {
                m[j * 32 + k] = toward.p()[j * toward.h() / 32 * toward.w() + k * toward.w() / 32] >>> 24 > 127;
            }
        }

        return m;
    }
}
