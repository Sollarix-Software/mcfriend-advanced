package net.donila.friend.client;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.donila.friend.McFriend;
import net.donila.friend.client.glow.GlowPalette;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.Secrets;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.TranslatableText;
import net.minecraft.text.OrderedText;

@ClientOnly
public final class ModSettingsScreen extends Screen {
    private final Screen parent;
    private final SettingsPanel panel = new SettingsPanel(this);
    private final WardrobePreview model = new WardrobePreview();
    private MatrixStack graphics;
    private int mouseX, mouseY;

    public ModSettingsScreen(Screen parent) {
        super(new TranslatableText("mcfriend.settings.title"));
        this.parent = parent;
    }

    @Override protected void init() { panel.init(width, height); }
    @Override public void onClose() { client.openScreen(parent); }
    void rebuildPanel() { init(client, width, height); }

    BooleanSupplier button(int x, int y, int w, int h, String label, Runnable press) {
        ButtonWidget widget = new ButtonWidget(x, y, w, h, new LiteralText(label), b -> press.run()) {
            @Override public void renderButton(MatrixStack g, int mx, int my, float delta) {
                // SettingsPanel paints the same frame and selection states on every version.
            }
        };
        addButton(widget);
        return widget::isHovered;
    }

    void field(int x, int y, int w, int h, String label, String value, int limit, boolean secret,
               boolean name, Consumer<String> edit) {
        TextFieldWidget box = new TextFieldWidget(textRenderer, x, y, w, h, new LiteralText(label));
        box.setMaxLength(limit);
        box.setText(value);
        box.setCursorToStart();
        if (secret) box.setRenderTextProvider((text, offset) -> new LiteralText(Secrets.mask(text)).asOrderedText());
        if (name) box.setSuggestion(value.isEmpty() ? tr("entity.mcfriend.borya") : null);
        box.setChangedListener(text -> {
            if (name) box.setSuggestion(text.isEmpty() ? tr("entity.mcfriend.borya") : null);
            if (name && text.codePointCount(0, text.length()) > CompanionLooks.MAX_NAME) {
                box.setText(text.substring(0, text.offsetByCodePoints(0, CompanionLooks.MAX_NAME)));
            } else edit.accept(text);
        });
        addButton(box);
    }

    void slider(int x, int y, int w, int h, String label, int initial, IntConsumer changed) {
        addButton(new SliderWidget(x, y, w, h, new LiteralText(label + "  " + initial), initial / 255.0) {
            @Override protected void updateMessage() { setMessage(new LiteralText(label + "  " + GlowPalette.value(value))); }
            @Override protected void applyValue() { changed.accept(GlowPalette.value(value)); }
        });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && panel.startDrag(mouseX, mouseY)) return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && panel.drag(deltaX)) return true;
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        panel.stopDrag();
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void render(MatrixStack graphics, int mouseX, int mouseY, float delta) {
        this.graphics = graphics;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        renderBackground(graphics);
        panel.background();
        super.render(graphics, mouseX, mouseY, delta);
        panel.draw(mouseX, mouseY);
        this.graphics = null;
    }

    String tr(String key, Object... args) { return new TranslatableText(key, args).getString(); }
    int measure(String text) { return textRenderer.getWidth(text); }
    String fit(String text, int width) { return textRenderer.trimToWidth(text, Math.max(0, width)); }
    void text(String text, int x, int y, int color) { drawStringWithShadow(graphics, textRenderer, text, x, y, color); }
    void rect(int x, int y, int w, int h, int color) { fill(graphics, x, y, x + w, y + h, color); }

    void wrap(String text, int x, int y, int w, int rows, int color) {
        for (OrderedText line : textRenderer.wrapLines(new LiteralText(text), w)) {
            if (rows-- <= 0) break;
            textRenderer.drawWithShadow(graphics, line, x + (w - textRenderer.getWidth(line)) / 2, y, color);
            y += 10;
        }
    }

    void hint(String text, int mx, int my) {
        renderOrderedTooltip(graphics, textRenderer.wrapLines(new LiteralText(text), 185), mx, my);
    }

    void image(String name, int x, int y, int w, int h) {
        client.getTextureManager().bindTexture(McFriend.id("textures/" + name + ".png"));
        drawTexture(graphics, x, y, w, h, 0.0F, 0.0F, 1, 1, 1, 1);
    }

    void head(int skin, int x, int y, int size) {
        client.getTextureManager().bindTexture(BoryaSkin.values()[skin].texture());
        drawTexture(graphics, x, y, size, size, 8.0F, 8.0F, 8, 8, 64, 64);
        drawTexture(graphics, x, y, size, size, 40.0F, 8.0F, 8, 8, 64, 64);
        SettingsArt.eyes(this, x, y, size);
    }

    void preview(int x, int y, int w, int h, int skin, int scarf, float angle, int ears, int expression, boolean zoom) {
        image("gui/okno/wardrobe", x, y, w, h);
        model.draw(graphics, x, y, w, h, skin, scarf, angle, mouseX, mouseY, ears, expression, zoom);
    }
}
