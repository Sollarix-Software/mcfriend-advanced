package net.donila.friend.storykit;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Details and confirmations share a native back action. */
final class KitInfo extends Screen {
    private final Screen parent;
    private final Component body;
    private final Component label;
    private final Runnable action;

    KitInfo(Screen parent, Component title, Component body, Component label, Runnable action) {
        super(title);
        this.parent = parent;
        this.body = body;
        this.label = label;
        this.action = action;
    }

    @Override protected void init() {
        int x = width / 2;
        if (label != null) {
            addRenderableWidget(Button.builder(label, b -> {
                minecraft.setScreen(parent);
                action.run();
            }).bounds(x - 151, height - 33, 149, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(label == null ? x - 100 : x + 2, height - 33, label == null ? 200 : 149, 20).build());
    }

    @Override public Component getNarrationMessage() { return title.copy().append(". ").append(body); }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        int y = 22;
        int lineWidth = Math.min(350, width - 34);
        for (var line : font.split(title, lineWidth)) {
            graphics.drawCenteredString(font, line, width / 2, y, 0xFFFFFF);
            y += 11;
        }
        y += 17;
        for (var line : font.split(body, lineWidth)) {
            if (y + 10 >= height - 36) break;
            graphics.drawCenteredString(font, line, width / 2, y, 0xDDDDDD);
            y += 11;
        }
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
}
