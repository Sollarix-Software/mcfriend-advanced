package net.donila.friend.client;

import java.util.function.BiConsumer;
import net.donila.friend.entity.CompanionMode.Choice;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.TranslatableText;


@ClientOnly
public final class CompanionModeScreen extends Screen {
    private final Screen parent;
    private final BiConsumer<Choice, Integer> create;

    public CompanionModeScreen(Screen parent, BiConsumer<Choice, Integer> create) {
        super(new TranslatableText("mcfriend.world.title"));
        this.parent = parent;
        this.create = create;
    }

    private void select(Choice choice) {
        if (ImpostorScreen.offer()) ImpostorScreen.confirm(this, level -> create.accept(choice, level));
        else create.accept(choice, 0);
    }

    @Override
    protected void init() {
        int center = width / 2;
        int top = height / 2 - 88;
        addButton(new ButtonWidget(center - 100, top + 26, 200, 20, new TranslatableText("mcfriend.world.shared"), b -> select(Choice.SHARED)));
        addButton(new ButtonWidget(center - 100, top + 78, 200, 20, new TranslatableText("mcfriend.world.personal"), b -> select(Choice.PERSONAL)));
        addButton(new ButtonWidget(center - 75, top + 156, 150, 20, new TranslatableText("gui.back"), b -> onClose()));
    }

    @Override
    public void render(MatrixStack graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        int top = height / 2 - 88;
        drawCenteredText(graphics, textRenderer, title, width / 2, top, 0xFFFFFF);
        description(graphics, "mcfriend.world.shared.info", top + 51, 0xDDDDDD);
        description(graphics, "mcfriend.world.personal.info", top + 103, 0xDDDDDD);
        description(graphics, "mcfriend.world.permanent", top + 131, 0xFFDD88);
    }

    private void description(MatrixStack graphics, String key, int y, int color) {
        for (net.minecraft.text.OrderedText line : textRenderer.wrapLines(new TranslatableText(key), Math.min(360, width - 24))) {
            textRenderer.drawWithShadow(graphics, line, (width - textRenderer.getWidth(line)) / 2.0F, y, color);
            y += textRenderer.fontHeight + 1;
        }
    }

    @Override public void onClose() { client.openScreen(parent); }
}
