package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

@ClientOnly
public final class ModSettingsScreen extends Screen {
    private final Screen parent;

    public ModSettingsScreen(Screen parent) {
        super(new TranslatableText("mcfriend.settings.title"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        client.openScreen(parent);
    }

    @Override
    protected void init() {
        int left = width / 2 - 100;
        int top = height / 2 - 36;
        addButton(new ButtonWidget(left, top, 200, 20, speechLabel(), button -> {
            BubbleHud.Where[] choices = BubbleHud.Where.values();
            BubbleHud.where(choices[(BubbleHud.where().ordinal() + 1) % choices.length]);
            button.setMessage(speechLabel());
        }));
        addButton(new ButtonWidget(left, top + 24, 200, 20, skinLabel(), button -> {
            BoryaSkin.cycle();
            button.setMessage(skinLabel());
        }));
        addButton(new ButtonWidget(left, top + 48, 200, 20, new TranslatableText("gui.done"), button -> onClose()));
    }

    private static Text skinLabel() {
        return new TranslatableText("mcfriend.settings.skin", new TranslatableText(BoryaSkin.selected().translationKey()));
    }

    private static Text speechLabel() {
        switch (BubbleHud.where()) {
            case ABOVE_HEAD:
                return new TranslatableText("mcfriend.settings.speech.head");
            case AND_THERE_AND_THERE:
                return new TranslatableText("mcfriend.settings.speech.both");
            default:
                return new TranslatableText("mcfriend.settings.speech.inventory");
        }
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        renderBackground(matrices);
        super.render(matrices, mouseX, mouseY, delta);
        drawCenteredText(matrices, textRenderer, title, width / 2, height / 2 - 58, 0xFFFFFF);
    }
}
