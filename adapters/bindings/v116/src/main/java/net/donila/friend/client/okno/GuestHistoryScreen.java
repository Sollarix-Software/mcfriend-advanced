package net.donila.friend.client.okno;

import java.util.List;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.platform.CompanionTag;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.OrderedText;

@ClientOnly
final class GuestHistoryScreen extends Screen {
    private final GuestPages pages;

    GuestHistoryScreen(CompanionTag data) {
        super(new LiteralText(data.getString("Guest")));
        pages = new GuestPages(data);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public boolean mouseClicked(double x, double y, int button) {
        return button == 0 && pages.click(x, y);
    }
    @Override public boolean mouseScrolled(double x, double y, double amount) { return pages.scroll(amount); }

    @Override public void render(MatrixStack g, int mouseX, int mouseY, float delta) {
        pages.draw(new GuestPages.Canvas<OrderedText>() {
            public void fill(int left, int top, int right, int bottom, int color) {
                net.minecraft.client.gui.DrawableHelper.fill(g, left, top, right, bottom, color);
            }
            public void center(String label, int x, int y, int color) {
                drawCenteredText(g, textRenderer, label, x, y, color);
            }
            public List<OrderedText> wrap(String text, int width) {
                return textRenderer.wrapLines(new LiteralText(text), width);
            }
            public void row(OrderedText line, int x, int y) {
                textRenderer.drawWithShadow(g, line, x, y, -1);
            }
        }, width, height);
    }
}
