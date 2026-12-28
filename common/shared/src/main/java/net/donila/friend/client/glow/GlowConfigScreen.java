package net.donila.friend.client.glow;

import java.util.function.IntConsumer;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.talk.Language;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

@ClientOnly
public final class GlowConfigScreen extends net.donila.friend.client.SettingsBase {
    private final Screen parent;
    private final GlowPalette palette = GlowPalette.current();

    public GlowConfigScreen(Screen parent) {
        super(Component.literal(Language.tr("Боря: Подсветка")));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 100;
        palette.sliders(x, (left, y, label, channel, apply) ->
            addRenderableWidget(new ChannelSlider(left, y, label, channel, apply)));

        int buttons = this.height - 28;
        addRenderableWidget(Button.builder(Component.literal(Language.tr("Сбросить")), button -> reset())
            .bounds(this.width / 2 - 154, buttons, 150, 20)
            .build());
        addRenderableWidget(Button.builder(Component.literal(Language.tr("Готово")), button -> onClose())
            .bounds(this.width / 2 + 4, buttons, 150, 20)
            .build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        prepareBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 6, 0xFFFFFF);
        int left = this.width / 2 - 100;
        graphics.drawString(this.font, Language.tr("Подсветка при поиске") + "  #" + GlowSettings.hex(palette.glowColor()), left, 20, 0xFFFFFF);
        swatch(graphics, left + 188, 16, palette.glowColor());
        graphics.drawString(this.font, Language.tr("Метка на локаторе") + "  #" + GlowSettings.hex(palette.markerColor()), left, 102, 0xFFFFFF);
        swatch(graphics, left + 188, 98, palette.markerColor());
    }

    @Override
    public void onClose() {
        palette.persist();
        if (this.minecraft != null) {
            this.minecraft.setScreen(parent);
        }
    }

    private void reset() {
        palette.reset();
        if (this.minecraft != null) {
            this.minecraft.setScreen(new GlowConfigScreen(parent));
        }
    }

    private static void swatch(GuiGraphics graphics, int x, int y, int rgb) {
        graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFF000000);
        graphics.fill(x, y, x + 16, y + 16, 0xFF000000 | rgb);
    }

    private static final class ChannelSlider extends AbstractSliderButton {
        private final String label;
        private final IntConsumer apply;

        private ChannelSlider(int x, int y, String label, int component, IntConsumer apply) {
            super(x, y, 200, 18, Component.empty(), component / 255.0);
            this.label = label;
            this.apply = apply;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            if (label == null) {
                return;
            }
            setMessage(Component.literal(label + ": " + GlowPalette.value(value)));
        }

        @Override
        protected void applyValue() {
            if (apply != null) {
                apply.accept(GlowPalette.value(value));
            }
        }
    }
}
