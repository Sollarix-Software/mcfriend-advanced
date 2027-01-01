package net.donila.friend.client;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.donila.friend.McFriend;
import net.donila.friend.client.glow.GlowPalette;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.Secrets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

@ClientOnly
public final class ModSettingsScreen extends SettingsBase {
    private final Screen parent;
    private final SettingsPanel panel = new SettingsPanel(this);
    private final WardrobePreview model = new WardrobePreview();
    private GuiGraphics graphics;
    private int mouseX, mouseY;

    public ModSettingsScreen(Screen parent) {
        super(Component.translatable("mcfriend.settings.title"));
        this.parent = parent;
    }

    @Override protected void init() { panel.init(width, height); }
    public void installPage(SettingsPanel.Page page, boolean selected) {
        if (panel.page != null) return;
        panel.page = page;
        panel.showingPage = selected;
        if (selected) page.enter();
    }

    @Override public void tick() {
        super.tick();
        if (panel.showingPage && panel.page.tick()) rebuildPanel();
    }

    @Override public void removed() {
        panel.leavePage();
        super.removed();
    }

    @Override public Component getNarrationMessage() {
        return panel.showingPage ? Component.literal(panel.page.narration()) : super.getNarrationMessage();
    }
    @Override public void onClose() { minecraft.setScreen(parent); }
    void rebuildPanel() { rebuildWidgets(); }

    BooleanSupplier button(int x, int y, int w, int h, String label, Runnable press) {
        // Give Minecraft focus, keyboard and narration handling. SettingsPanel draws the button.
        Button widget = Button.builder(Component.literal(label), b -> press.run()).bounds(x, y, w, h).build();
        addWidget(widget);
        return () -> widget.isFocused() || widget.isMouseOver(mouseX, mouseY);
    }

    void field(int x, int y, int w, int h, String label, String value, int limit, boolean secret,
               boolean name, Consumer<String> edit) {
        EditBox box = secret ? new SecretBox(font, x, y, w, h) : new EditBox(font, x, y, w, h, Component.literal(label));
        box.setMaxLength(limit);
        box.setValue(value);
        if (name) box.setHint(Component.translatable("entity.mcfriend.borya"));
        box.setResponder(text -> {
            if (name && text.codePointCount(0, text.length()) > CompanionLooks.MAX_NAME) {
                box.setValue(text.substring(0, text.offsetByCodePoints(0, CompanionLooks.MAX_NAME)));
            } else edit.accept(text);
        });
        addRenderableWidget(box);
    }

    void slider(int x, int y, int w, int h, String label, int initial, IntConsumer changed) {
        addRenderableWidget(new AbstractSliderButton(x, y, w, h, Component.literal(label + "  " + initial), initial / 255.0) {
            @Override protected void updateMessage() { setMessage(Component.literal(label + "  " + GlowPalette.value(value))); }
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
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics, mouseX, mouseY, delta);
        this.graphics = graphics;
        panel.background();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.graphics = graphics;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        prepareBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        panel.draw(mouseX, mouseY);
        this.graphics = null;
    }

    String tr(String key, Object... args) { return Component.translatable(key, args).getString(); }
    int measure(String text) { return font.width(text); }
    String fit(String text, int width) { return font.plainSubstrByWidth(text, Math.max(0, width)); }
    void text(String text, int x, int y, int color) { graphics.drawString(font, text, x, y, color, color != SettingsArt.INK); }
    void rect(int x, int y, int w, int h, int color) { graphics.fill(x, y, x + w, y + h, color); }

    void wrap(String text, int x, int y, int w, int rows, int color) {
        for (var line : font.split(Component.literal(text), w)) {
            if (rows-- <= 0) break;
            graphics.drawCenteredString(font, line, x + w / 2, y, color);
            y += 10;
        }
    }

    void hint(String text, int mx, int my) {
        graphics.renderTooltip(font, Component.literal(text), mx, my);
    }

    void image(String name, int x, int y, int w, int h) {
        graphics.blit(McFriend.id("textures/" + name + ".png"), x, y, w, h, 0.0F, 0.0F, 1, 1, 1, 1);
    }

    void head(int skin, int x, int y, int size) {
        var texture = BoryaSkins.byId(skin).texture();
        graphics.blit(texture, x, y, size, size, 8.0F, 8.0F, 8, 8, 64, 64);
        graphics.blit(texture, x, y, size, size, 40.0F, 8.0F, 8, 8, 64, 64);
        SettingsArt.eyes(this, x, y, size);
    }

    void preview(int x, int y, int w, int h, int skin, int scarf, float angle, int ears, int expression, boolean zoom) {
        image("gui/okno/wardrobe", x, y, w, h);
        model.draw(graphics, x, y, w, h, skin, scarf, angle, mouseX, mouseY, ears, expression, zoom);
    }

    private static final class SecretBox extends EditBox {
        private SecretBox(net.minecraft.client.gui.Font font, int x, int y, int width, int height) {
            super(font, x, y, width, height, Component.translatable("mcfriend.settings.ai.key"));
            setMaxLength(512);
            setFormatter((text, offset) -> FormattedCharSequence.forward(Secrets.mask(text == null ? "" : text), Style.EMPTY));
        }

        @Override
        protected MutableComponent createNarrationMessage() {
            return Component.translatable("mcfriend.settings.ai.key");
        }
    }
}
