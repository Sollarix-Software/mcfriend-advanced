package net.donila.friend.forge.hub;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class HubGameScreen extends Screen {
    private final Screen parent;
    private boolean saved = true;

    HubGameScreen(Screen parent) {
        super(label("game"));
        this.parent = parent;
    }

    private static Component label(String key, Object... args) {
        return Component.translatable("mcfriend.hub." + key, args);
    }

    @Override
    protected void init() {
        HubGameOptions.load();
        setting(0, "publish", () -> HubPresence.publish, () -> HubPresence.publish = !HubPresence.publish);
        setting(1, "name", () -> HubPresence.showName, () -> HubPresence.showName = !HubPresence.showName);
        setting(2, "watch", () -> HubPresence.watch, () -> HubPresence.watch = !HubPresence.watch);
        setting(3, "mini", () -> HubPresence.miniatures, () -> HubPresence.miniatures = !HubPresence.miniatures);
        setting(4, "tab", () -> HubPresence.icons, () -> HubPresence.icons = !HubPresence.icons);
        var server = minecraft.getCurrentServer();
        String key = server == null ? null : HubGameOptions.serverKey(server.ip);
        if (key != null) {
            setting(5, "server", () -> !HubPresence.disabled.contains(key), () -> {
                if (HubPresence.disabled.add(key)) HubPresence.disconnect();
                else HubPresence.disabled.remove(key);
            });
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(width / 2 - 100, height / 2 + 79, 200, 20).build());
    }

    private void setting(int index, String key, BooleanSupplier value, Runnable toggle) {
        addRenderableWidget(Button.builder(label(key, flag(value)), button -> {
            toggle.run();
            saved = HubGameOptions.save();
            button.setMessage(label(key, flag(value)));
        }).bounds(width / 2 - 136, height / 2 - 63 + 22 * index, 272, 20).build());
    }

    private Component flag(BooleanSupplier value) {
        return label(value.getAsBoolean() ? "on" : "off");
    }

    @Override public void onClose() { minecraft.setScreen(parent); }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        int x = width / 2, y = height / 2;
        graphics.fill(x - 151, y - 110, x + 151, y + 108, 0xED141A22);
        graphics.fill(x - 151, y - 110, x + 151, y - 108, 0xFFFFB85B);
        graphics.drawCenteredString(font, title, x, y - 99, 0xFFFFFF);
        Component state = HubLinkScreen.session().paired()
                ? label("presence." + HubPresence.status().name().toLowerCase(Locale.ROOT)) : label("status.ready");
        graphics.drawCenteredString(font, saved ? state : label("unsaved"), x, y - 82, 0xFFCF88);
        super.render(graphics, mouseX, mouseY, delta);
    }
}
