package net.donila.friend.client.skills;

import net.donila.friend.platform.ClientOnly;
import java.util.List;
import java.util.function.ToIntFunction;
import static net.donila.friend.client.skills.SkillAnimation.heldDown;

@ClientOnly
final class SkillTooltip {
    interface Text {
        void draw(String value, int x, int y, int color);
    }

    interface Picture {
        void draw(FightScreen.TextRow row, int x, int y);
    }

    private final ToIntFunction<String> width;
    private final List<FightScreen.TextRow> rows;
    final int x, y, w, h, ox, ay;
    final float scale;

    SkillTooltip(List<FightScreen.TextRow> rows, ToIntFunction<String> width, long now, long since,
                 int cx, int cy, float right, float withTop) {
        this.width = width;
        this.rows = rows;
        double elapsed = since < 0L ? -1.0 : now - since - 6000.0;
        int widest = 0;
        for (FightScreen.TextRow row : rows) {
            if (row.tail != null) {
                row.width = heldDown(elapsed / 300.0, 0.0, 1.0);
                row.tailA = SkillAnimation.smooth(heldDown((elapsed - 300.0) / 2500.0, 0.0, 1.0));
                double second = elapsed - 7800.0;
                row.wider2 = heldDown(second / 300.0, 0.0, 1.0);
                row.tail2A = SkillAnimation.smooth(heldDown((second - 300.0) / 2500.0, 0.0, 1.0));
            }
            widest = Math.max(widest, width(row));
        }
        w = widest;
        h = rows.size() == 1 ? 8 : rows.size() * 10;
        boolean down = cy - 12 - h - 4 < withTop + 4.0F;
        ay = down ? cy + 12 : cy - 12;
        boolean fitsRight = cx + 12 + w + 8 <= right;
        ox = fitsRight ? cx + 12 : cx - 12;
        x = fitsRight ? ox + 4 : ox - w - 4;
        y = down ? ay + 4 : ay - h - 4;
        scale = (float)Math.max(0.0, SkillAnimation.withFlight(Math.min(1.0, (now - since) / 160.0)));
    }

    private int width(FightScreen.TextRow s) {
        int w = width.applyAsInt(s.t);
        if (s.tail != null && s.width > 0.0) {
            w += (int)Math.round((4 + width.applyAsInt(s.tail)) * s.width);
        }

        if (s.tail2 != null && s.wider2 > 0.0) {
            w += (int)Math.round((width.applyAsInt(s.tail2) + 4 + FightScreen.PICTURE_SH) * s.wider2);
        }

        return w;
    }

    void draw(Text text, Picture picture) {
        int yy = y;
        for (int i = 0; i < rows.size(); i++) {
            FightScreen.TextRow row = rows.get(i);
            int c = 0xFF000000 | row.c;
            text.draw(row.t, x, yy, c);
            if (row.tail != null) {
                int next = x + width.applyAsInt(row.t) + 4;
                text.draw(row.tail, next, yy, SkillAnimation.withAlpha(c, row.tailA));
                if (row.tail2 != null && row.tail2A > 0) {
                    int x2 = next + width.applyAsInt(row.tail);
                    text.draw(row.tail2, x2, yy, SkillAnimation.withAlpha(c, row.tail2A));
                    picture.draw(row, x2 + width.applyAsInt(row.tail2) + 4, yy - 2);
                }
            }
            yy += i == 0 ? 12 : 10;
        }
    }
}
