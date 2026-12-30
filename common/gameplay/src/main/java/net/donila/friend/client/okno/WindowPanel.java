package net.donila.friend.client.okno;

import static net.donila.friend.client.okno.WindowSession.share2;
import static net.donila.friend.client.okno.WindowSession.size;

import net.donila.friend.client.okno.BoryaWindowScreen.Canvas;
import net.donila.friend.entity.BoryaSack;
import java.util.Random;
import java.util.function.IntFunction;
import java.util.function.BiConsumer;
import net.donila.friend.okno.BoryaWindowState;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Language;
import net.donila.friend.task.IronThings;
import net.donila.friend.task.WoodenThings;

@ClientOnly
final class WindowPanel {
    private WindowPanel() {}

    enum Meter { HEALTH, FOOD, ENERGY }

    static void frameBox(Canvas g, double t) {
        int[] floor2 = size(t);
        int x = 185 - floor2[0];
        int y = 122 - floor2[1];
        int w = 2 * floor2[0];
        int h = 2 * floor2[1];
        if (w > 24 && h > 25) {
            g.fill(x + 12, y + 12, x + w - 12, y + h - 13, -15527149);
        }

        along(g, x, y, w, 5, 12);
        along(g, x, y + h - 13, w, 240, 13);
        across(g, x, y, h, 0, 12);
        across(g, x + w - 12, y, h, 362, 12);
        g.frame(x, y, 0.0F, 5.0F, 26, 26);
        g.frame(x + w - 26, y, 348.0F, 5.0F, 26, 26);
        g.frame(x, y + h - 26, 0.0F, 227.0F, 26, 26);
        g.frame(x + w - 26, y + h - 26, 348.0F, 227.0F, 26, 26);
    }

    private static void along(Canvas g, int x, int y, int w, int v, int tt) {
        int d = x;

        while (d < x + w) {
            int s = d + 2;

            while (s < 26) {
                s += 16;
            }

            while (s >= 348) {
                s -= 16;
            }

            int n = Math.min(x + w - d, 348 - s);
            g.frame(d, y, s, v, n, tt);
            d += n;
        }
    }

    private static void across(Canvas g, int x, int y, int h, int u, int tt) {
        int d = y;

        while (d < y + h) {
            int s = d + 7;

            while (s < 31) {
                s += 16;
            }

            while (s >= 227) {
                s -= 16;
            }

            int n = Math.min(y + h - d, 227 - s);
            g.frame(x, d, u, s, tt, n);
            d += n;
        }
    }

    static void right(Canvas g, BoryaWindowState with) {
        int x = 208;
        g.box(203, 30, 353, 58);
        String where = Language.tr("Где он:");
        String what = Language.tr("Что делает:");
        String need = Language.tr("Ему нужно:");
        g.label(where, x, 35, -4934476);
        g.box(203, 62, 353, 104);
        g.label(what, x, 67, -4934476);
        g.box(203, 108, 353, 170);
        g.box(203, 174, 353, 206);
        g.label(need, x, 179, -4934476);
        if (with != null) {
            if (g.inEdge()) {
                g.label("X: ?   Y: ?   Z: ?", x, 47, -1);
            } else {
                g.label("X: " + with.x() + "   Y: " + with.y() + "   Z: " + with.z(), x, 47, -1);
            }

            if (!g.inOtherWorld()) {
                g.distance(with, x + g.width(where + " "), 35);
            }

            int ty = 80;
            int trX = x + 20;
            g.icon(with, x, ty);
            g.task(Language.tr(with.task2()), trX, ty, 348 - trX);

            stripe(g, Meter.HEALTH, 112, share2(with.health(), with.healthFrom()), -2086872, -38310, -7466992);
            stripe(g, Meter.FOOD, 131, share2(with.satiety(), with.satietyFrom()), -1010146, -15254, -6663672);
            stripe(g, Meter.ENERGY, 150, share2(with.strength(), with.strengthFrom()), -13719312, -7415553, -15442278);
            if (with.block2() >= 0.0F) {
                int ny = 188;
                g.dirt(x, ny);
                g.label(Language.tr("Блоки"), x + 20, ny + 4, -1);
                int px = x + 28 + g.width(Language.tr("Блоки"));
                int step = Math.max(4, Math.min(12, (348 - px) / 10));
                meter(g, px, ny + 3, step, with.block2(), -7644629, -4617643, -10864616);
            }

            if (with.thing() != 0) {
                boolean fine = with.block2() >= 0.0F;
                float scale = fine ? 0.75F : 1.0F;
                int step2 = fine ? 13 : 18;
                int vx = fine ? x + g.width(need) + 6 : x;
                int vy = fine ? 176 : 188;

                for (WoodenThings.Thing in : WoodenThings.Thing.values()) {
                    for (WoodenThings.Tier st : WoodenThings.Tier.values()) {
                        WoodenThings.Order z2 = new WoodenThings.Order(in, st);
                        if ((with.thing() & z2.bit()) != 0 && vx + step2 <= 351) {
                            g.wood(z2, vx, vy, scale);
                            vx += step2;
                        }
                    }
                }

                for (IronThings.ArmorPiece d3 : IronThings.ArmorPiece.values()) {
                    if ((with.thing() & d3.bit()) != 0 && vx + step2 <= 351) {
                        g.armor(d3, vx, vy, scale);
                        vx += step2;
                    }
                }
            }
        }
    }

    private static void stripe(Canvas g, Meter icon, int y, float share2, int color2, int lightN, int shadow) {
        g.meterIcon(icon, 208, y);
        meter(g, 232, y + 4, 12, share2, color2, lightN, shadow);
    }

    private static void meter(Canvas g, int px, int py, int step, float share, int color2, int lightN, int shadow) {
        int full = share <= 0.0F ? 0 : Math.max(1, Math.round(share * 10.0F));
        for (int i = 0; i < 10; i++) {
            int x1 = px + i * step;
            int x2 = x1 + step - 1;
            g.fill(x1, py, x2, py + 10, -16119286);
            if (i < full) {
                g.fill(x1 + 1, py + 1, x2 - 1, py + 9, color2);
                g.fill(x1 + 1, py + 1, x2 - 1, py + 3, lightN);
                g.fill(x1 + 1, py + 7, x2 - 1, py + 9, shadow);
            } else {
                g.fill(x1 + 1, py + 1, x2 - 1, py + 9, -14277082);
            }
        }
    }

    static <T> void history(Canvas g, WindowSession session, int count,
                            IntFunction<? extends Iterable<T>> lines, BiConsumer<T, Integer> draw) {
        String[] tabs = {Language.tr("Реплики"), Language.tr("Характер"), Language.tr("Знакомые"), Language.tr("Наша история")};
        for (int i = 0; i < tabs.length; i++) {
            boolean active = session.historyOpen && session.tab == i;
            int left = WindowSession.start(i), right = WindowSession.start(i + 1) - 1;
            g.fill(left, 212, right, 230, active ? 0xff574831 : 0xff303030);
            if (active) g.fill(left, 228, right, 230, 0xffffce66);
            String label = active ? Language.tr("‹ назад") : tabs[i];
            while (label.length() > 1 && g.width(label) > right - left - 4) label = label.substring(0, label.length() - 1);
            g.label(label, (left + right - g.width(label)) / 2, 217, active ? 0xffffdc8b : -1);
        }
        if (!session.historyOpen) return;

        g.fill(14, 28, 356, 208, 0xff171717);
        int row = 0;
        for (int i = 0; i < count; i++) {
            for (T line : lines.apply(i)) {
                int y = session.rowY(row++);
                if (y >= 0) draw.accept(line, y);
            }
            row++;
        }
        session.historyRows(row);
        if (count == 0) g.label(session.tab == 0 ? Language.tr("Боря пока ничего не сказал") : Language.tr("Пока нет записей"), 21, 34, -1);
    }

    static String distance(BoryaWindowState state, double x, double y, double z) {
        double dx = state.x() + 0.5 - x;
        double dy = state.y() - y;
        double dz = state.z() + 0.5 - z;
        return WindowSession.far2(Math.sqrt(dx * dx + dy * dy + dz * dz));
    }

    static boolean key(WindowSession session, boolean window, boolean held, boolean inventory, Runnable close) {
        if (session.close >= 0L) return true;
        if (window ? !held : inventory) close.run();
        return window || inventory;
    }

    static void noise(Canvas g, float scale, long now, int x1, int y1, int x2, int y2) {
        g.fill(x1, y1, x2, y2, -15198184);
        int step2 = Math.max(2, Math.round(scale));
        Random lot = new Random(now / 50L);

        for (int y = y1; y < y2; y += step2) {
            for (int x = x1; x < x2; x += step2) {
                int v = 40 + lot.nextInt(200);
                g.fill(x, y, Math.min(x + step2, x2), Math.min(y + step2, y2), 0xFF000000 | v << 16 | v << 8 | v);
            }
        }
    }

    interface Equipment<T> {
        T slot(int index);
        T main(BoryaWindowState state);
        T offhand(BoryaWindowState state);
        boolean empty(T stack);
        int own(T stack);
        void cell(int x, int y, int size);
        void item(T stack, int x, int y, float scale);
        void highlight(int x, int y);
        void armorIcon(int i, int x, int y);
        void toolIcon(int i, int x, int y);
    }

    private static <T> T held(Equipment<T> g, BoryaWindowState state, int i) {
        if (state == null || BoryaSack.IN_WINDOW[i] == 35) return null;
        int cell = BoryaSack.IN_WINDOW[i];
        T main = g.main(state);
        if (g.own(main) == cell) return main;
        T offhand = g.offhand(state);
        return g.own(offhand) == cell ? offhand : null;
    }

    static <T> void equipment(Equipment<T> g, BoryaWindowState state) {
        for (int i = 0; i < 4; i++) {
            int x = 17;
            int y = 30 + i * 38;
            T what = g.slot(8 + i);
            g.cell(x, y, 32);
            if (g.empty(what)) g.armorIcon(i, x, y);
            else g.item(what, x + 4, y + 4, 1.5F);
        }
        for (int i = 0; i < BoryaSack.IN_WINDOW.length; i++) {
            int x = WindowSession.toolX(i);
            int y = 184;
            T what = g.slot(i);
            g.cell(x, y, 22);
            if (g.empty(what)) {
                what = held(g, state, i);
                if (what == null || g.empty(what)) {
                    g.toolIcon(i, x, y);
                    continue;
                }
                g.highlight(x, y);
            }
            g.item(what, x + 3, y + 3, 1.0F);
        }
    }

    static <T> T hover(Equipment<T> g, BoryaWindowState state, WindowSession session, int mouseX, int mouseY) {
        float mx = (mouseX - session.x0) / session.k;
        float my = (mouseY - session.y0) / session.k;
        if (mx >= 17 && mx < 49) {
            for (int i = 0; i < 4; i++) {
                int y = 30 + i * 38;
                if (my >= y && my < y + 32) return g.slot(8 + i);
            }
        }
        if (my >= 184 && my < 206) {
            for (int i = 0; i < BoryaSack.IN_WINDOW.length; i++) {
                int x = WindowSession.toolX(i);
                if (mx >= x && mx < x + 22) {
                    T stack = g.slot(i);
                    return g.empty(stack) ? held(g, state, i) : stack;
                }
            }
        }
        return null;
    }
}
