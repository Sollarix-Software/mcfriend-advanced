package net.donila.friend.forge.hub;

import net.donila.friend.story.StoryHost;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** First integration screen. No world, script or network requests are created here. */
final class StoriesScreen extends Screen {
    private static final ResourceLocation BOOK = new ResourceLocation("mcfriend", "textures/gui/skills/mine/icon_enchanted_book.png");
    private final Screen parent;
    private final Component description;
    private final Component version;

    StoriesScreen(Screen parent, StoryHost.Registration kit) {
        super(Component.translatable("mcfriend.hub.stories").append(" · ").append(kit.descriptor().kind().title()));
        this.parent = parent;
        this.description = Component.translatable(kit.menu().descriptionKey());
        var host = StoryHost.describe();
        this.version = Component.literal(kit.descriptor().kind().title() + " " + kit.descriptor().addonVersion()
                + "  /  StoryHost " + host.major() + "." + host.minor());
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(width / 2 - 100, height / 2 + 50, 200, 20).build());
    }

    @Override
    public Component getNarrationMessage() {
        return title.copy().append(". ").append(description).append(". ").append(version);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        int x = width / 2, y = height / 2;
        MyBoryaScreen.panel(graphics, x, y);
        graphics.blit(BOOK, x - 16, y - 73, 32, 32, 0F, 0F, 16, 16, 16, 16);
        graphics.drawCenteredString(font, title, x, y - 33, 0xFFCF88);
        int row = y - 12;
        for (var line : font.split(description, 238)) {
            graphics.drawCenteredString(font, line, x, row, 0xFFFFFF);
            row += 11;
        }
        graphics.drawCenteredString(font, version, x, y + 30, 0xADC3D9);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
}
