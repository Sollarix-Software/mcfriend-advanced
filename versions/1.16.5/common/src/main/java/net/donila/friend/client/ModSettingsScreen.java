package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

@ClientOnly
public final class ModSettingsScreen extends Screen {
    public ModSettingsScreen() {
        super(new TranslatableText("mcfriend.settings.title"));
    }

    @Override
    protected void init() {
        int left = width / 2 - 100;
        int top = height / 2 - 23;
        addButton(new ButtonWidget(left, top, 200, 20, speechLabel(), button -> {
            BubbleHud.Where[] choices = BubbleHud.Where.values();
            BubbleHud.where(choices[(BubbleHud.where().ordinal() + 1) % choices.length]);
            button.setMessage(speechLabel());
        }));
        addButton(new ButtonWidget(left, top + 24, 200, 20, new TranslatableText("gui.done"), button -> onClose()));
    }

    private static Text speechLabel() {
        String key = switch (BubbleHud.where()) {
            case ABOVE_HEAD -> "mcfriend.settings.speech.head";
            case ABOVE_INVENTORY -> "mcfriend.settings.speech.inventory";
            case AND_THERE_AND_THERE -> "mcfriend.settings.speech.both";
        };
        return new TranslatableText(key);
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        renderBackground(matrices);
        super.render(matrices, mouseX, mouseY, delta);
        drawCenteredText(matrices, textRenderer, title, width / 2, height / 2 - 45, 0xFFFFFF);
    }
}
