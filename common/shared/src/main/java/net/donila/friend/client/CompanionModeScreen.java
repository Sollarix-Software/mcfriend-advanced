package net.donila.friend.client;

import java.util.function.Consumer;
import net.donila.friend.entity.CompanionMode.Choice;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

@ClientOnly
public final class CompanionModeScreen extends SettingsBase {
    private final Screen parent;
    private final Consumer<Choice> create;

    public CompanionModeScreen(Screen parent, Consumer<Choice> create) {
        super(Component.translatable("mcfriend.world.title"));
        this.parent = parent;
        this.create = create;
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = height / 2 - 88;
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.world.shared"), b -> create.accept(Choice.SHARED))
            .bounds(center - 100, top + 26, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.world.personal"), b -> create.accept(Choice.PERSONAL))
            .bounds(center - 100, top + 78, 200, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_BACK, b -> onClose())
            .bounds(center - 75, top + 156, 150, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        super.render(graphics, mouseX, mouseY, delta);
        int top = height / 2 - 88;
        graphics.drawCenteredString(font, title, width / 2, top, 0xFFFFFF);
        description(graphics, "mcfriend.world.shared.info", top + 51, 0xDDDDDD);
        description(graphics, "mcfriend.world.personal.info", top + 103, 0xDDDDDD);
        description(graphics, "mcfriend.world.permanent", top + 131, 0xFFDD88);
    }

    private void description(GuiGraphics graphics, String key, int y, int color) {
        for (var line : font.split(Component.translatable(key), Math.min(360, width - 24))) {
            graphics.drawCenteredString(font, line, width / 2, y, color);
            y += font.lineHeight + 1;
        }
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
}
