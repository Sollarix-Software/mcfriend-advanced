package net.donila.friend.client.okno;

import java.util.Locale;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Language;

/** Animation, camera controls and speech history in logical window coordinates. */
@ClientOnly
final class WindowSession {
    static final double END = 335.0;
    private static final int VISIBLE_ROWS = 15;
    private long opened = Long.MIN_VALUE;
    private double closeFrom;
    private boolean plaquePlayed;
    private boolean dragging;
    private int historyOffset;
    private int historyRows;
    boolean historyOpen;
    int tab;
    private java.util.List<String> traits = java.util.Collections.emptyList();
    private java.util.List<String> friends = java.util.Collections.emptyList();
    private java.util.List<String> album = java.util.Collections.emptyList();

    void profile(net.donila.friend.platform.CompanionTag tag) {
        traits = tag.strings("Character");
        friends = tag.strings("Friends");
        album = tag.strings("Memories");
    }

    java.util.List<String> rows() {
        return tab == 1 ? traits : tab == 2 ? friends : album;
    }

    int count(int speech) { return tab == 0 ? speech : rows().size(); }
    static int start(int index) { return 16 + 338 * index / 4; }
    long close = -1L;
    float k = 1.0F;
    int pixelsPerUnit = 1;
    float x0;
    float y0;

    void arrange(int width, int height, double guiScale) {
        int p = (int)Math.max(1.0, Math.floor(Math.min(0.6 * width / 370.0, 0.75 * height / 244.0)));
        k = (float)(p / guiScale);
        pixelsPerUnit = p;
        x0 = (float)(Math.floor((width - 370 * p) / 2.0) / guiScale);
        y0 = (float)(Math.floor((height - 244 * p) / 2.0 + 3 * p) / guiScale);
    }

    double moment(long now, Runnable openSound, Runnable plaqueSound) {
        if (opened == Long.MIN_VALUE) {
            opened = now;
            openSound.run();
        }
        if (close >= 0L) return Math.max(0.0, closeFrom - (now - close));
        double t = Math.min(now - opened, END);
        if (!plaquePlayed && t >= 125.0) {
            plaquePlayed = true;
            plaqueSound.run();
        }
        return t;
    }

    void close(long now, Runnable immediately, Runnable closeSound) {
        if (close >= 0L) return;
        if (opened == Long.MIN_VALUE) {
            immediately.run();
            return;
        }
        close = now;
        closeFrom = Math.min(now - opened, END);
        dragging = false;
        BoryaCamera.release2();
        closeSound.run();
    }

    boolean click(double mouseX, double mouseY, boolean left) {
        if (close >= 0L) return true;
        double x = (mouseX - x0) / k;
        double y = (mouseY - y0) / k;
        if (left && x >= 16 && x < 354 && y >= 212 && y < 230) {
            release(true);
            int pixel = (int)x;
            int next = 0;
            while (next < 3 && pixel >= start(next + 1)) next++;
            historyOpen = !historyOpen || tab != next;
            tab = next;
            historyOffset = 0;
            return true;
        }
        if (historyOpen) return true;
        if (!left || x < 54 || x >= 196 || y < 31 || y >= 175 || !BoryaCamera.may()) return false;
        dragging = true;
        BoryaCamera.take2();
        return true;
    }

    boolean drag(double dx, double dy) {
        if (!dragging) return false;
        BoryaCamera.pulls2(dx / (144.0F * k), dy / (146.0F * k));
        return true;
    }

    boolean release(boolean left) {
        if (!left || !dragging) return false;
        dragging = false;
        BoryaCamera.release2();
        return true;
    }

    boolean scroll(double amount) {
        if (!historyOpen) return false;
        historyOffset = clampRow(historyOffset - (int)Math.signum(amount) * 3);
        return true;
    }

    private int clampRow(int row) {
        return Math.max(0, Math.min(Math.max(0, historyRows - VISIBLE_ROWS), row));
    }

    void historyRows(int rows) {
        historyRows = rows;
        historyOffset = clampRow(historyOffset);
    }

    int rowY(int row) {
        int offset = row - historyOffset;
        return offset < 0 || offset >= VISIBLE_ROWS ? -1 : 34 + offset * 11;
    }

    static String message(String text, String translated, String english, String speaker, String title,
                          boolean addressed, long now, long tick) {
        if (translated.isEmpty()) translated = english;
        if (!translated.isEmpty() && !"ru".equals(Language.lang())) text = translated;
        long seconds = Math.max(0L, (now - tick) / 20L);
        String elapsed = String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
        String prefix = Language.tr("%s назад").replace("%s", elapsed) + " · ";
        prefix += (speaker.isEmpty() ? title : speaker) + " · ";
        if (addressed) prefix += Language.tr("говорит тебе") + " · ";
        return prefix + text;
    }

    static double heldDown(double x, double a, double b) {
        return Math.max(a, Math.min(b, x));
    }

    static double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    static double withFlight(double t, double c1) {
        double c3 = c1 + 1.0;
        return 1.0 + c3 * Math.pow(t - 1.0, 3.0) + c1 * Math.pow(t - 1.0, 2.0);
    }

    static double springy(double t, double a, double p) {
        if (t <= 0.0) {
            return 0.0;
        }

        if (t >= 1.0) {
            return 1.0;
        }

        a = Math.max(1.0, a);
        double s = p / (Math.PI * 2) * Math.asin(1.0 / a);
        return a * Math.pow(2.0, -10.0 * t) * Math.sin((t - s) * 2.0 * Math.PI / p) + 1.0;
    }

    static double move2(double t, double t0, double t1) {
        double p = heldDown((t - t0) / Math.max(1.0, t1 - t0), 0.0, 1.0);
        return p >= 1.0 ? 1.0 : withFlight(p, 1.4);
    }

    static int[] size(double t) {
        double ex = move2(t, 0.0, 96.0);
        double ey = move2(t, 64.0, 160.0);
        return new int[]{(int)Math.round(14.0 + 173.0 * ex), (int)Math.round(14.0 + 110.0 * ey)};
    }

    static String far2(double block) {
        long n = Math.round(block);
        if (block < 1.0) {
            return Language.tr("рядом с тобой");
        }

        if (!Language.isRussian()) {
            // Свой формат расстояния у языка из ui_<код>.json; у английского и без перевода — английский с «block/blocks».
            String format = Language.english2() ? null : Language.lookup(Language.lang(), "в %d блоках от тебя");
            if (format != null) {
                return String.format(Locale.ROOT, format, n);
            }
            return n + (n == 1L ? " block" : " blocks") + " away";
        }

        boolean one = n % 10L == 1L && n % 100L != 11L;
        return "в " + n + (one ? " блоке" : " блоках") + " от тебя";
    }

    static int toolX(int i) {
        return i < 7 ? 17 + i * 22 : 175;
    }

    static float share2(float howMany, float from) {
        return from <= 0.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, howMany / from));
    }
}
