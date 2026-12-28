package net.donila.friend.client.glow;

import java.util.function.IntConsumer;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Language;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.LiteralText;

@ClientOnly
public final class GlowConfigScreen extends Screen {
    private final Screen parent;
    private final GlowPalette palette = GlowPalette.current();

    public GlowConfigScreen(Screen parent) {
        super(new LiteralText(Language.tr("Боря: Подсветка")));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 100;
        palette.sliders(x, (left, y, label, channel, apply) ->
            addButton(new ChannelSlider(left, y, label, channel, apply)));

        int buttons = this.height - 28;
        addButton(new ButtonWidget(x, buttons, 98, 20, new LiteralText(Language.tr("Сбросить")), button -> reset()));
        addButton(new ButtonWidget(x + 102, buttons, 98, 20, new LiteralText(Language.tr("Готово")), button -> onClose()));
    }

    @Override
    public void render(MatrixStack graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        drawCenteredText(graphics, textRenderer, getTitle(), this.width / 2, 6, 0xFFFFFF);
        int left = this.width / 2 - 100;
        textRenderer.draw(graphics, Language.tr("Подсветка при поиске") + "  #" + GlowSettings.hex(palette.glowColor()), left, 20, 0xFFFFFF);
        swatch(graphics, left + 188, 16, palette.glowColor());
        textRenderer.draw(graphics, Language.tr("Метка на локаторе") + "  #" + GlowSettings.hex(palette.markerColor()), left, 102, 0xFFFFFF);
        swatch(graphics, left + 188, 98, palette.markerColor());
    }

    @Override
    public void onClose() {
        palette.persist();
        if (this.client != null) {
            this.client.openScreen(parent);
        }
    }

    private void reset() {
        palette.reset();
        if (this.client != null) {
            this.client.openScreen(new GlowConfigScreen(parent));
        }
    }

    private static void swatch(MatrixStack graphics, int x, int y, int rgb) {
        fill(graphics, x - 1, y - 1, x + 17, y + 17, 0xFF000000);
        fill(graphics, x, y, x + 16, y + 16, 0xFF000000 | rgb);
    }

    private static final class ChannelSlider extends SliderWidget {
        private final String label;
        private final IntConsumer apply;

        private ChannelSlider(int x, int y, String label, int component, IntConsumer apply) {
            super(x, y, 200, 18, new LiteralText(""), component / 255.0);
            this.label = label;
            this.apply = apply;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            if (label == null) {
                return;
            }
            setMessage(new LiteralText(label + ": " + GlowPalette.value(value)));
        }

        @Override
        protected void applyValue() {
            if (apply != null) {
                apply.accept(GlowPalette.value(value));
            }
        }
    }
}
