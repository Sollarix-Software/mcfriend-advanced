package net.donila.friend.client.okno;

import java.util.List;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.CompanionTag;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

@ClientOnly
final class GuestHistoryScreen extends WindowScreenBase {
    private final GuestPages pages;

    GuestHistoryScreen(CompanionTag data) {
        super(Component.literal(data.getString("Guest")));
        pages = new GuestPages(data);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return button == 0 && pages.click(mouseX, mouseY);
    }
    @Override protected boolean scrollHistory(double amount, java.util.function.BooleanSupplier fallback) { return pages.scroll(amount); }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        pages.draw(new GuestPages.Canvas<FormattedCharSequence>() {
            public void fill(int left, int top, int right, int bottom, int color) {
                graphics.fill(left, top, right, bottom, color);
            }
            public void center(String label, int x, int y, int color) {
                graphics.drawCenteredString(font, label, x, y, color);
            }
            public List<FormattedCharSequence> wrap(String text, int width) {
                return font.split(Component.literal(text), width);
            }
            public void row(FormattedCharSequence line, int x, int y) {
                graphics.drawString(font, line, x, y, -1, true);
            }
        }, width, height);
    }
}
