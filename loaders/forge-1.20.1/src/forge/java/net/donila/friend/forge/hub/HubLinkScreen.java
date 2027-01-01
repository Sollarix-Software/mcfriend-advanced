package net.donila.friend.forge.hub;

import java.net.URI;
import java.util.Locale;
import java.util.stream.Collectors;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class HubLinkScreen extends Screen {
    private static final HubSession SESSION = new HubSession(task -> Minecraft.getInstance().execute(task));
    private final Screen parent;
    private Button action;
    private Button back;

    @SubscribeEvent
    public static void menu(ScreenEvent.Init.Post event) {
        if (!"1".equals(System.getenv("MCFRIEND_HUB_CI"))) return;
        Screen screen = event.getScreen();
        if (screen instanceof TitleScreen || (screen instanceof PauseScreen && !screen.children().isEmpty())) {
            event.addListener(Button.builder(text("title"), button ->
                    Minecraft.getInstance().setScreen(new HubLinkScreen(screen))).bounds(8, 6, 94, 20).build());
        }
    }

    private HubLinkScreen(Screen parent) {
        super(text("title"));
        this.parent = parent;
        SESSION.open();
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("mcfriend.hub." + key, args);
    }

    @Override
    protected void init() {
        action = addRenderableWidget(Button.builder(text("connect"), button -> {
            if (SESSION.paired()) {
                SESSION.forget();
            } else if (!SESSION.code().isEmpty()) {
                Util.getPlatform().openUri(URI.create(HubClient.VERIFICATION_URI));
            } else {
                SESSION.start();
            }
            updateButtons();
        }).bounds(width / 2 - 102, height / 2 + 47, 204, 20).build());
        back = addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(width / 2 - 102, height / 2 + 71, 204, 20).build());
        updateButtons();
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public void removed() { SESSION.close(); }

    @Override
    public void tick() {
        SESSION.tick();
        updateButtons();
    }

    private void updateButtons() {
        boolean pending = !SESSION.code().isEmpty();
        action.active = SESSION.status() != HubSession.Status.REQUESTING;
        action.setMessage(text(SESSION.paired() ? "forget" : pending ? "open" : "connect"));
        back.setMessage(Component.translatable(pending || !action.active ? "gui.cancel" : "gui.back"));
    }

    private Component statusText() {
        if (SESSION.status() == HubSession.Status.THROTTLED) {
            return text("status.throttled", SESSION.retryIn());
        }
        return text("status." + SESSION.status().name().toLowerCase(Locale.ROOT));
    }

    @Override
    public Component getNarrationMessage() {
        var message = title.copy().append(". ").append(statusText());
        if (SESSION.paired()) return message.append(" ID " + SESSION.installationId());
        if (!SESSION.code().isEmpty()) message.append(" " + SESSION.code());
        if (showWarning()) message.append(". ").append(text("checkDevices"));
        return message;
    }

    private boolean showWarning() {
        return !SESSION.code().isEmpty() || SESSION.status() == HubSession.Status.UNAVAILABLE
                || SESSION.status() == HubSession.Status.RELINK;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        int x = width / 2, y = height / 2;
        graphics.fill(x - 151, y - 104, x + 151, y + 104, 0xED141A22);
        graphics.fill(x - 151, y - 104, x + 151, y - 102, 0xFFFFB85B);
        graphics.drawCenteredString(font, title, x, y - 89, 0xFFFFFF);
        graphics.drawString(font, "CI", x + 125, y - 89, 0xFFB85B);
        graphics.drawCenteredString(font, statusText(), x, y - 65,
                SESSION.status() == HubSession.Status.CONNECTED ? 0x90EEB1 : 0xFFCF88);

        if (!SESSION.code().isEmpty()) {
            graphics.drawCenteredString(font, HubClient.VERIFICATION_URI, x, y - 44, 0xDDEAFF);
            graphics.pose().pushPose();
            graphics.pose().translate(x, y - 20, 0);
            graphics.pose().scale(2, 2, 1);
            graphics.drawCenteredString(font, SESSION.code(), 0, 0, 0xFFFFFF);
            graphics.pose().popPose();
            graphics.drawCenteredString(font, text("expires", SESSION.secondsLeft()), x, y + 10, 0xCCD4DF);
        } else if (SESSION.paired()) {
            HubClient.Device device = SESSION.device();
            if (device != null) {
                graphics.drawCenteredString(font, font.plainSubstrByWidth(device.name(), 275), x, y - 46, 0xFFFFFF);
                drawScopes(graphics, device, "appearance:", y - 11);
                drawScopes(graphics, device, "presence:", y + 3);
            }
            graphics.drawCenteredString(font, "ID " + SESSION.installationId(), x, y - 30, 0xDDEAFF);
            graphics.drawCenteredString(font, text("revoke"), x, y + 24, 0xCCD4DF);
        } else {
            graphics.drawCenteredString(font, text("hint"), x, y - 36, 0xFFFFFF);
            graphics.drawCenteredString(font, text("permissions"), x, y - 17, 0xDDEAFF);
            graphics.drawCenteredString(font, text("memory"), x, y + 10, 0xCCD4DF);
        }
        if (showWarning()) {
            graphics.drawCenteredString(font, text("checkDevices"), x, y + 27, 0xFFCF88);
        }
        super.render(graphics, mouseX, mouseY, delta);
    }

    private void drawScopes(GuiGraphics graphics, HubClient.Device device, String prefix, int y) {
        String scopes = device.scopes().stream().filter(scope -> scope.startsWith(prefix))
                .collect(Collectors.joining("   "));
        graphics.drawCenteredString(font, scopes, width / 2, y, 0xDDEAFF);
    }
}
