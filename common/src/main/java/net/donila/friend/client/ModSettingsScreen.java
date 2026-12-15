package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

@ClientOnly
public final class ModSettingsScreen extends Screen {
    private final Screen parent;

    public ModSettingsScreen(Screen parent) {
        super(Component.translatable("mcfriend.settings.title"));
        this.parent = parent;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    protected void init() {
        int left = width / 2 - 100;
        int top = height / 2 - 35;
        addRenderableWidget(Button.builder(speechLabel(), button -> {
            BubbleHud.Where[] choices = BubbleHud.Where.values();
            BubbleHud.where(choices[(BubbleHud.where().ordinal() + 1) % choices.length]);
            button.setMessage(speechLabel());
        }).bounds(left, top, 200, 20).build());
        addRenderableWidget(Button.builder(skinLabel(), button -> {
            BoryaSkins.cycle();
            button.setMessage(skinLabel());
        }).bounds(left, top + 24, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.glow"),
            button -> minecraft.setScreen(new net.donila.friend.client.glow.GlowConfigScreen(this)))
            .bounds(left, top + 48, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
            .bounds(left, top + 72, 200, 20).build());
    }

    private static Component skinLabel() {
        return Component.translatable("mcfriend.settings.skin", BoryaSkins.get().name());
    }

    private static Component speechLabel() {
        String key = switch (BubbleHud.where()) {
            case ABOVE_HEAD -> "mcfriend.settings.speech.head";
            case ABOVE_INVENTORY -> "mcfriend.settings.speech.inventory";
            case AND_THERE_AND_THERE -> "mcfriend.settings.speech.both";
        };
        return Component.translatable(key);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, height / 2 - 57, 0xFFFFFF);
    }
}
