package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

/** Drawing in GUI pixels, shared by both Minecraft widget APIs. */
@ClientOnly
final class SettingsArt {
    static final int GOLD = 0xFFFFD664, INK = 0xFF251807, WHITE = 0xFFFFF5DF, MUTED = 0xFFD4C8AB;
    static final int[] WOOL = {0xC52D27, 0xF47D13, 0xFFCE29, 0x80C824, 0x16999D,
        0x3958C8, 0x9E39CC, 0xF68FB0, 0xE9EDF1, 0x28272D};
    private static final String[] PAW = {
        "..##.##..", "..##.##..", ".........", "##.....##", "##.###.##",
        "..#####..", ".#######.", ".#######.", "..##.##.."
    };
    private static final String[] GEAR = {
        "....##....", ".##.##.##.", ".########.", "..##..##..", "###....###",
        "###....###", "..##..##..", ".########.", ".##.##.##.", "....##...."
    };
    private static final String[] CLOUD = {
        "...####....", "..##..##...", ".##....###.", "##.......##",
        "##..###..##", ".##..#..##.", "..#######.."
    };
    private final ModSettingsScreen ui;

    SettingsArt(ModSettingsScreen ui) { this.ui = ui; }

    void edge(int x, int y, int w, int h, int color) {
        ui.rect(x, y, w, 1, color);
        ui.rect(x, y + h - 1, w, 1, color);
        ui.rect(x, y, 1, h, color);
        ui.rect(x + w - 1, y, 1, h, color);
    }

    void frame(int x, int y, int w, int h) {
        ui.rect(x + 2, y + 3, w, h, 0x78000000);
        ui.image("gui/okno/borya_window_frame", x, y, w, h);
        ui.rect(x + 8, y + h - 34, w - 16, 1, 0xFFD4A841);
    }

    void center(String text, int x, int y, int w, int color) {
        String shown = ui.fit(text, w);
        ui.text(shown, x + (w - ui.measure(shown)) / 2, y, color);
    }

    void tag(String text, int x, int y, int w) {
        String shown = ui.fit(text, w - 12);
        int size = ui.measure(shown) + 8;
        ui.rect(x + (w - size) / 2, y, size, 14, 0xD014101B);
        center(shown, x, y + 3, w, WHITE);
    }

    void button(int x, int y, int w, int h, String label, boolean hover, boolean selected, boolean primary) {
        int base = primary ? hover ? 0xFFFFDB7B : 0xFFEAB84E
            : selected ? 0xFF493A2D : hover ? 0xFF525363 : 0xFF38383F;
        ui.rect(x, y, w, h, 0xFF09090D);
        ui.rect(x + 1, y + 1, w - 2, h - 2, base);
        ui.rect(x + 1, y + 1, w - 2, 1, primary ? 0xFFFFE598 : 0xFF757580);
        ui.rect(x + 1, y + h - 3, w - 2, 2, primary ? 0xFFAA7326 : 0xFF222128);
        if (selected || hover) edge(x, y, w, h, hover ? WHITE : GOLD);
        if (!label.isEmpty()) center(label, x + 3, y + (h - 8) / 2, w - 6, primary ? INK : selected ? GOLD : WHITE);
    }

    void tab(int x, int y, int w, String label, int index, boolean active, boolean hover) {
        button(x, y, w, 22, "", hover, false, false);
        if (active) ui.rect(x + 2, y + 19, w - 4, 2, GOLD);
        int color = active ? GOLD : WHITE;
        String[] icon = index == 0 ? PAW : index == 1 ? GEAR : CLOUD;
        boolean compact = ui.measure(label) > w - 22;
        String text = ui.fit(label, w - (compact ? 6 : 22));
        int start = x + (w - ui.measure(text) - (compact ? 0 : 16)) / 2;
        if (compact) {
            ui.text(text, start, y + 6, color);
            return;
        }
        for (int row = 0; row < icon.length; row++) {
            for (int i = 0; i < icon[row].length(); i++) {
                if (icon[row].charAt(i) == '#') ui.rect(start + i, y + (22 - icon.length) / 2 + row, 1, 1, color);
            }
        }
        ui.text(text, start + 16, y + 6, color);
    }

    void slot(int x, int y, int w, int h, boolean selected, boolean hover) {
        ui.rect(x, y, w, h, 0xFF19191F);
        edge(x, y, w, h, hover ? WHITE : selected ? GOLD : 0xFF686771);
        if (selected) edge(x + 1, y + 1, w - 2, h - 2, 0xFFBE8329);
    }

    static void eyes(ModSettingsScreen ui, int x, int y, int size) {
        int eye = Math.max(3, size * 3 / 10);
        for (int i = 0; i < 2; i++) {
            int dx = x + (i == 0 ? 1 : size - eye - 1), dy = y + size / 3;
            ui.rect(dx, dy, eye, eye + 1, 0xFFFFE259);
            ui.rect(dx + eye / 4, dy + 1, (eye + 1) / 2, eye - 1, 0xFF17111A);
        }
    }

    void mark(int x, int y, boolean remove) {
        for (int i = 0; i < 7; i++) {
            int offset = remove ? i : i < 2 ? i + 2 : 6 - i;
            ui.rect(x + i, y + offset + 1, 2, 2, 0xFF1E1415);
            ui.rect(x + i, y + offset, 2, 2, remove ? 0xFFFF5454 : GOLD);
            if (remove) ui.rect(x + i, y + 6 - i, 2, 2, 0xFFFF5454);
        }
    }

    void scarf(int x, int y, int size, int color) {
        int pixel = Math.max(1, size / 10);
        int left = x + (size - pixel * 8) / 2;
        int top = y + (size - pixel * 6) / 2;
        int shade = 0xFF000000 | ((color & 0xFEFEFE) >> 1);
        for (int i = 0; i < 4; i++) {
            int dx = left + i * pixel, dy = top + (i + 1) * pixel;
            ui.rect(dx, dy, (8 - i * 2) * pixel, pixel * 2, shade);
            ui.rect(dx, dy, (8 - i * 2) * pixel, pixel, color | 0xFF000000);
        }
        ui.rect(left, top, 8 * pixel, pixel, 0xFF000000 | color);
        ui.rect(left, top, 8 * pixel, pixel, 0x50FFFFFF);
        ui.rect(left + pixel, top + pixel, 6 * pixel, pixel, shade);
    }
}
