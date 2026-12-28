package net.donila.friend.client.wheel;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.client.wheel.WheelLayout.Button;
import net.donila.friend.platform.ClientOnly;

/** Identical geometry and alpha for the immediate-mode and buffered renderers. */
@ClientOnly
final class WheelLines {
    private WheelLines() {}

    interface Brush {
        void vertex(float x, float y, int color);
    }

    static void draw(WheelSession wheel, Brush brush) {
        float qo = Math.max(0.0F, Math.min(1.0F, wheel.question.o));
        float R = wheel.radius * wheel.question.m * wheel.scale;
        if (qo > 0.03F) {
            float r0 = Math.max(R, (float)Math.hypot(wheel.centerW * wheel.scale / 2.0F + 4.0F, wheel.centerH * wheel.scale / 2.0F + 4.0F)) * 1.8F;
            spot(brush, wheel.cx, wheel.cy, r0, 0.34F * qo);
        }

        List<float[]> ray = new ArrayList<>();
        List<Button> whose = new ArrayList<>();
        List<Button> all = new ArrayList<>(wheel.outgoing);
        all.addAll(wheel.button);

        for (Button toward : all) {
            if (!(toward.body.o < 0.03F)) {
                float dx = toward.body.x - wheel.cx;
                float dy = toward.body.y - wheel.cy;
                float d = (float)Math.hypot(dx, dy);
                if (!(d < 1.0F)) {
                    float ux = dx / d;
                    float uy = dy / d;
                    float s = toward.growth() * wheel.scale;
                    float hw = toward.w * s / 2.0F;
                    float hh = 20.0F * s / 2.0F;
                    float t1 = d - Math.min(ux != 0.0F ? hw / Math.abs(ux) : Float.MAX_VALUE, uy != 0.0F ? hh / Math.abs(uy) : Float.MAX_VALUE) - 3.0F;
                    if (t1 - R >= 2.0F) {
                        ray.add(new float[]{ux, uy, R, t1});
                        whose.add(toward);
                    }
                }
            }
        }

        List<float[]> arc2 = qo > 0.03F ? WheelLayout.arcRingShape(ray, whose, R) : List.of();

        for (int passageWay = 0; passageWay < 3; passageWay++) {
            float shift = passageWay == 0 ? 1.5F : 0.0F;

            for (float[] arc : arc2) {
                float thickness = passageWay == 1 ? 3.0F : 1.0F;
                int color2 = passageWay == 0
                    ? argb(0.6F * qo, 0.0F, 0.0F, 0.0F)
                    : (passageWay == 1 ? argb(0.38F * qo, 0.0F, 0.0F, 0.0F) : argb(0.62F * qo, 1.0F, 1.0F, 1.0F));
                arc(brush, wheel.cx + shift, wheel.cy + shift, R, arc[0], arc[1], thickness, color2);
            }

            for (int i = 0; i < ray.size(); i++) {
                float[] l = ray.get(i);
                Button toward = whose.get(i);
                float o = Math.min(1.0F, toward.body.o);
                float bright = 0.62F + 0.38F * toward.n2;
                float thickness = passageWay == 1 ? 3.0F : 1.0F + 0.6F * toward.n2;
                int color2 = passageWay == 0
                    ? argb(0.6F * o, 0.0F, 0.0F, 0.0F)
                    : (passageWay == 1 ? argb(0.38F * o, 0.0F, 0.0F, 0.0F) : argb(bright * o, 1.0F, 1.0F, 1.0F));
                line(
                    brush,
                    wheel.cx + l[0] * l[2] + shift,
                    wheel.cy + l[1] * l[2] + shift,
                    wheel.cx + l[0] * l[3] + shift,
                    wheel.cy + l[1] * l[3] + shift,
                    thickness,
                    color2
                );
            }
        }

    }

    private static void line(Brush brush, float x0, float y0, float x1, float y1, float thickness, int color2) {
        float dx = x1 - x0;
        float dy = y1 - y0;
        float d = (float)Math.hypot(dx, dy);
        if (!(d < 0.01F)) {
            float nx = -dy / d * thickness / 2.0F;
            float ny = dx / d * thickness / 2.0F;
            brush.vertex(x0 + nx, y0 + ny, color2);
            brush.vertex(x0 - nx, y0 - ny, color2);
            brush.vertex(x1 - nx, y1 - ny, color2);
            brush.vertex(x1 + nx, y1 + ny, color2);
        }
    }

    private static void arc(Brush brush, float cx, float cy, float R, float offFrom, float to, float thickness, int color2) {
        int PIECE = Math.max(1, (int)Math.ceil((to - offFrom) / Math.toRadians(4.0)));
        float step2 = (to - offFrom) / PIECE;

        for (int i = 0; i < PIECE; i++) {
            float a = offFrom + i * step2;
            float b = a + step2;
            line(
                brush,
                cx + R * (float)Math.cos(a - 0.002F),
                cy + R * (float)Math.sin(a - 0.002F),
                cx + R * (float)Math.cos(b + 0.002F),
                cy + R * (float)Math.sin(b + 0.002F),
                thickness,
                color2
            );
        }
    }

    private static void spot(Brush brush, float cx, float cy, float r, float ALPHA) {
        int PIECE = 48;
        int middle = argb(ALPHA, 0.0F, 0.0F, 0.0F);
        int edge = argb(0.0F, 0.0F, 0.0F, 0.0F);

        for (int i = 0; i < PIECE; i++) {
            double a = (Math.PI * 2) * i / PIECE;
            double b = (Math.PI * 2) * (i + 1) / PIECE;
            brush.vertex(cx, cy, middle);
            brush.vertex(cx + r * (float)Math.cos(a), cy + r * (float)Math.sin(a), edge);
            brush.vertex(cx + r * (float)Math.cos(b), cy + r * (float)Math.sin(b), edge);
            brush.vertex(cx, cy, middle);
        }
    }

    static int argb(float a, float r, float g, float b) {
        return (int)(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F) << 24 | (int)(r * 255.0F) << 16 | (int)(g * 255.0F) << 8 | (int)(b * 255.0F);
    }

    static int argbColor(float a, int rgb) {
        return Math.max(4, (int)(Math.max(0.0F, Math.min(1.0F, a)) * 255.0F)) << 24 | rgb;
    }
}
