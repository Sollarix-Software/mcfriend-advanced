package net.donila.friend.client.wheel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import net.donila.friend.wheel.WheelShow;

/** Screen-independent coordinates, animation and hit testing for the radial menu. */
final class WheelLayout {
    private WheelLayout() {}

    static float arrange(List<Button> buttons, float cx, float cy, float radius, int screenWidth, int screenHeight,
                         ToIntFunction<WheelShow.Answer> labelWidth) {
        float ban = 2.0F * radius;
        int n = buttons.size();
        float[] x = new float[n];
        float[] y = new float[n];
        int[] w = new int[n];

        for (int i = 0; i < n; i++) {
            Button toward = buttons.get(i);
            toward.w = Math.min(200, Math.max(64, labelWidth.applyAsInt(toward.answer) + 20));
            w[i] = toward.w;
        }

        for (int r = 52; r <= 700; r += 2) {
            for (int i = 0; i < n; i++) {
                double θ = (Math.PI * 2) * i / n;
                x[i] = (float)(1.3F * r * Math.sin(θ));
                y[i] = (float)(-r * Math.cos(θ));
            }

            if (!intersect(x, y, w, ban)) {
                break;
            }
        }

        float width = ban / 2.0F;
        float height = ban / 2.0F;

        for (int i = 0; i < n; i++) {
            width = Math.max(width, Math.abs(x[i]) + w[i] / 2.0F);
            height = Math.max(height, Math.abs(y[i]) + 10.0F);
        }

        float scale = Math.max(0.35F, Math.min(1.0F, Math.min((screenWidth / 2.0F - 12.0F) / (width + 6.0F), (screenHeight / 2.0F - 12.0F) / (height + 6.0F))));

        for (int i = 0; i < n; i++) {
            Button toward = buttons.get(i);
            toward.placeX = cx + x[i] * scale;
            toward.placeY = cy + y[i] * scale;
        }
        return scale;
    }

    private static boolean intersect(float[] x, float[] y, int[] w, float ban) {
        for (int i = 0; i < x.length; i++) {
            if (Math.abs(x[i]) < (w[i] + ban) / 2.0F + 24.0F && Math.abs(y[i]) < (20.0F + ban) / 2.0F + 24.0F) {
                return true;
            }

            for (int j = i + 1; j < x.length; j++) {
                if (Math.abs(x[i] - x[j]) < (w[i] + w[j]) / 2.0F + 5.0F && Math.abs(y[i] - y[j]) < 25.0F) {
                    return true;
                }
            }
        }

        return false;
    }

    static List<String> wrap(String text, ToIntFunction<String> width) {
        List<String> lines2 = new ArrayList<>();
        String now2 = "";

        for (String word2 : text.trim().split("\\s+")) {
            String trial = now2.isEmpty() ? word2 : now2 + " " + word2;
            if (!now2.isEmpty() && !(width.applyAsInt(trial) * 1.3333334F <= 150.0F)) {
                lines2.add(now2);
                now2 = word2;
            } else {
                now2 = trial;
            }
        }

        lines2.add(now2);
        return lines2;
    }

    static boolean under(float scale, Button toward, double mouseX, double mouseY) {
        float s = toward.growth() * scale;
        return toward.body.o > 0.5F && Math.abs(mouseX - toward.body.x) <= toward.w * s / 2.0F && Math.abs(mouseY - toward.body.y) <= 20.0F * s / 2.0F;
    }

    static void pointAt(Button toward, boolean above, long now2) {
        float goals2 = above ? 1.0F : 0.0F;
        if (goals2 != toward.nTo || toward.nBegan < 0L) {
            toward.nOffFrom = toward.n2;
            toward.nTo = goals2;
            toward.nBegan = now2;
        }
    }

    static void stepAim(Button toward, long now2) {
        if (toward.nBegan >= 0L) {
            float p = Math.min(1.0F, (float)(now2 - toward.nBegan) / 150.0F);
            toward.n2 = toward.nOffFrom + (toward.nTo - toward.nOffFrom) * (1.0F - (float)Math.pow(1.0F - p, 3.0));
        }
    }

    static List<float[]> arcRingShape(List<float[]> ray, List<Button> whose, float R) {
        List<float[]> gaps = new ArrayList<>();

        for (int i = 0; i < ray.size(); i++) {
            float[] l = ray.get(i);
            Button toward = whose.get(i);
            float floor2 = 4.0F * (1.0F + 0.5F * toward.n2) * Math.min(1.0F, toward.body.o) / Math.max(1.0F, R);
            float φ = (float)Math.atan2(l[1], l[0]);
            gaps.add(new float[]{φ - floor2, φ + floor2});
        }

        gaps.sort((a, b) -> Float.compare(a[0], b[0]));
        List<float[]> merged = new ArrayList<>();

        for (float[] r2 : gaps) {
            float[] last = merged.isEmpty() ? null : merged.get(merged.size() - 1);
            if (last != null && r2[0] <= last[1]) {
                last[1] = Math.max(last[1], r2[1]);
            } else {
                merged.add(new float[]{r2[0], r2[1]});
            }
        }

        float circle = (float) (Math.PI * 2);
        if (merged.size() > 1 && merged.get(merged.size() - 1)[1] >= merged.get(0)[0] + circle) {
            merged.get(0)[0] = merged.remove(merged.size() - 1)[0] - circle;
        }

        List<float[]> arc2 = new ArrayList<>();
        if (merged.isEmpty()) {
            arc2.add(new float[]{0.0F, circle});
            return arc2;
        }

        for (int i = 0; i < merged.size(); i++) {
            float offFrom = merged.get(i)[1];
            float to = i + 1 < merged.size() ? merged.get(i + 1)[0] : merged.get(0)[0] + circle;
            if (to > offFrom) {
                arc2.add(new float[]{offFrom, to});
            }
        }

        return arc2;
    }

    private static float bendPath(int bendPath, float p) {
        if (bendPath == 0) {
            float c1 = 1.35F;
            float c3 = c1 + 1.0F;
            return 1.0F + c3 * (float)Math.pow(p - 1.0F, 3.0) + c1 * (float)Math.pow(p - 1.0F, 2.0);
        } else {
            return p * p * p;
        }
    }

    static final class Button {
        final WheelShow.Answer answer;
        final Body body = new Body();
        int w;
        float placeX;
        float placeY;
        float n2;
        float nOffFrom;
        float nTo;
        long nBegan = -1L;
        boolean pressed;

        Button(WheelShow.Answer answer) {
            this.answer = answer;
        }

        float growth() {
            return this.body.m * (1.0F + 0.06F * this.n2);
        }
    }

    static final class Body {
        float x;
        float y;
        float o;
        float m;
        float offFromX;
        float offFromY;
        float offFromO;
        float offFromM;
        float toX;
        float toY;
        float toO;
        float toM;
        long began;
        int length;
        int delay;
        int bendPath = -1;

        void alongLead(float x, float y, float o, float m, int length, int delay, int bendPath, long now2) {
            this.offFromX = this.x;
            this.offFromY = this.y;
            this.offFromO = this.o;
            this.offFromM = this.m;
            this.toX = x;
            this.toY = y;
            this.toO = o;
            this.toM = m;
            this.length = length;
            this.delay = delay;
            this.bendPath = bendPath;
            this.began = now2;
        }

        boolean step2(long now2) {
            if (this.bendPath < 0) {
                return false;
            } else {
                float p = this.length <= 0 ? 1.0F : Math.min(1.0F, Math.max(0.0F, (float)(now2 - this.began - this.delay) / this.length));
                float e = bendPath(this.bendPath, p);
                this.x = this.offFromX + (this.toX - this.offFromX) * e;
                this.y = this.offFromY + (this.toY - this.offFromY) * e;
                this.m = this.offFromM + (this.toM - this.offFromM) * e;
                float q = this.toO > this.offFromO ? Math.min(1.0F, p * 1.7F) : p;
                this.o = this.offFromO + (this.toO - this.offFromO) * q;
                if (p >= 1.0F) {
                    this.bendPath = -1;
                    return false;
                } else {
                    return true;
                }
            }
        }
    }
}
