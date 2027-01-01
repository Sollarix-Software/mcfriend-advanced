package net.donila.friend.forge.hub;

import net.donila.friend.story.StoryHost.Registration;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Local story entry. Neither an account nor the experimental network client is needed. */
final class MyBoryaScreen extends Screen {
    private static final ResourceLocation FACE = new ResourceLocation("mcfriend", "textures/gui/sprites/skills/face_1.png");
    private final Screen parent;
    private final Registration kit;

    MyBoryaScreen(Screen parent, Registration kit) {
        super(Component.translatable("mcfriend.hub.title"));
        this.parent = parent;
        this.kit = kit;
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = height / 2 + (HubBinding.ENABLED ? -6 : 6);
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.hub.stories"),
                button -> minecraft.setScreen(new StoriesScreen(this, kit))).bounds(x, y, 200, 20).build());
        if (HubBinding.ENABLED) {
            addRenderableWidget(Button.builder(Component.literal("Borya Hub"),
                    button -> minecraft.setScreen(new HubLinkScreen(this))).bounds(x, y + 24, 200, 20).build());
            y += 24;
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.back"),
                button -> onClose()).bounds(x, y + 24, 200, 20).build());
    }

    static void panel(GuiGraphics graphics, int x, int y) {
        graphics.fill(x - 134, y - 86, x + 134, y + 86, 0xF1141A22);
        graphics.fill(x - 134, y - 86, x + 134, y - 84, 0xFFFFB85B);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        int x = width / 2, y = height / 2;
        panel(graphics, x, y);
        graphics.blit(FACE, x - 20, y - 74, 40, 40, 0F, 0F, 16, 16, 16, 16);
        graphics.drawCenteredString(font, title, x, y - 24, 0xFFCF88);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
}
