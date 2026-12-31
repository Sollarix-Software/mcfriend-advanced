package net.donila.friend.client.okno;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.CompanionTag;
import net.donila.friend.talk.Language;

/** A static, viewer-specific snapshot. No container, terrain, live camera or inventory. */
@ClientOnly
final class GuestPages {
    private final String name;
    private final List<String> friends, memories;
    private boolean album;
    private int x, y, width, offset, limit;

    GuestPages(CompanionTag snapshot) {
        name = snapshot.getString("Guest");
        friends = snapshot.strings("Friends");
        memories = snapshot.strings("Memories");
    }

    interface Canvas<T> {
        void fill(int left, int top, int right, int bottom, int color);
        void center(String label, int cx, int top, int color);
        List<T> wrap(String text, int width);
        void row(T line, int x, int y);
    }

    <T> void draw(Canvas<T> g, int w, int h) {
        width = Math.min(350, w - 24);
        int height = Math.min(224, h - 24);
        x = (w - width) / 2;
        y = (h - height) / 2;
        g.fill(0, 0, w, h, 0x80000000);
        g.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF937852);
        g.fill(x, y, x + width, y + height, 0xF9211D1A);
        g.center(name, x + width / 2, y + 7, 0xFFFFE6AC);
        for (int i = 0; i < 2; i++) {
            int left = x + i * width / 2;
            boolean selected = (i == 1) == album;
            g.fill(left + 1, y + 21, left + width / 2 - 1, y + 40, selected ? 0xFF735A3C : 0xFF38312B);
            g.center(Language.tr(i == 0 ? "Знакомые" : "Наша история"), left + width / 4, y + 26,
                selected ? 0xFFFFE6AC : 0xFFCBC4BB);
        }
        List<T> lines = new ArrayList<>();
        for (String row : album ? memories : friends) lines.addAll(g.wrap(row, width - 18));
        if (lines.isEmpty()) lines.addAll(g.wrap(Language.tr("Пока нет записей"), width - 18));
        int count = Math.max(1, (height - 56) / 12);
        limit = Math.max(0, lines.size() - count);
        offset = Math.min(offset, limit);
        for (int i = 0; i < count && i + offset < lines.size(); i++) {
            g.row(lines.get(offset + i), x + 8, y + 48 + i * 12);
        }
        if (limit > 0) {
            int bar = (height - 60) * offset / limit;
            g.fill(x + width - 5, y + 45 + bar, x + width - 3, y + 55 + bar, 0xFFFFE6AC);
        }
    }

    boolean click(double mouseX, double mouseY) {
        if (mouseX < x || mouseX >= x + width || mouseY < y + 21 || mouseY >= y + 40) return false;
        album = mouseX >= x + width / 2;
        offset = 0;
        return true;
    }

    boolean scroll(double amount) {
        offset = Math.max(0, Math.min(limit, offset - (int)Math.signum(amount) * 3));
        return true;
    }
}
