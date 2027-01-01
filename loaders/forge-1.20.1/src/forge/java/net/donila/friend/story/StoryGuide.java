package net.donila.friend.story;

import net.minecraft.client.Minecraft;
import net.donila.friend.client.StoryArt;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Local instructions only. Forge supplies the installed mod set. */
@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class StoryGuide extends Screen {
    private final Screen parent;
    private static final Component LABEL = Component.translatable("mcfriend.hub.story_help");
    private static final Component STEPS = Component.translatable("mcfriend.hub.story_steps");

    @SubscribeEvent
    public static void attach(ScreenEvent.Init.Post event) {
        if (event.getScreen() instanceof SelectWorldScreen worlds && StoryHost.active().isEmpty()) {
            int w = Math.min(120, worlds.width / 2 - 60);
            event.addListener(Button.builder(LABEL, button -> Minecraft.getInstance().setScreen(new StoryGuide(worlds)))
                    .bounds(6, worlds.width < 456 ? 3 : 12, w, worlds.width < 456 ? 17 : 20).build());
        }
    }

    private StoryGuide(Screen parent) {
        super(LABEL);
        this.parent = parent;
    }

    @Override protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(width / 2 - 100, height - 34, 200, 20).build());
    }

    @Override public Component getNarrationMessage() { return title.copy().append(". ").append(STEPS); }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 20, 0xFFFFFF);
        var lines = font.split(STEPS, Math.min(330, width - 32));
        int h = Math.min(130, Math.max(48, height - 90 - lines.size() * 12));
        int w = Math.min(width - 36, h * 2);
        int y = 38 + Math.max(0, (height - 90 - lines.size() * 12 - h) / 2);
        StoryArt.draw(graphics, "story_help", (width - w) / 2, y, w, h);
        y += h + 11;
        for (var line : lines) {
            graphics.drawCenteredString(font, line, width / 2, y, 0xDDDDDD);
            y += 12;
        }
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
}
