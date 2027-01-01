package net.donila.friend.forge.hub;

import java.net.URI;
import java.util.Locale;
import java.util.stream.Collectors;

import net.donila.friend.client.HubWardrobePreview;
import net.donila.friend.story.StoryHost;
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
    static HubSession session() { return SESSION; }
    private final Screen parent;
    private final HubWardrobePreview preview = new HubWardrobePreview();
    private HubClient.Appearance displayed;
    private HubWardrobePreview.Look look;
    private boolean details;
    private Button toggle;
    private Button refresh;
    private Button action;
    private Button back;
    private Button inGame;
    private Button cloud;

    @SubscribeEvent
    public static void menu(ScreenEvent.Init.Post event) {
        var stories = StoryHost.active();
        if (stories.isEmpty() && !HubBinding.ENABLED) return;
        Screen screen = event.getScreen();
        if (screen instanceof TitleScreen || (screen instanceof PauseScreen && !screen.children().isEmpty())) {
            Component label = stories.isPresent() ? Component.translatable("mcfriend.story.title") : text("title");
            event.addListener(Button.builder(label, button -> Minecraft.getInstance().setScreen(
                    stories.<Screen>map(kit -> new MyBoryaScreen(screen, kit)).orElseGet(() -> new HubLinkScreen(screen))))
                    .bounds(8, 6, 94, 20).build());
        }
    }

    HubLinkScreen(Screen parent) {
        super(text("title"));
        this.parent = parent;
        SESSION.open();
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("mcfriend.hub." + key, args);
    }

    @Override
    protected void init() {
        int left = width / 2 - 141;
        int row = height / 2 + 51;
        inGame = addRenderableWidget(Button.builder(text("game"), button -> HubPresence.gameSettings(this))
                .bounds(left, height / 2 - 98, 91, 17).build());
        cloud = addRenderableWidget(Button.builder(text("cloud"), button -> minecraft.setScreen(new HubCloudScreen(this)))
                .bounds(left + 191, height / 2 - 98, 91, 17).build());
        toggle = addRenderableWidget(Button.builder(text("device"), button -> {
            details = !details;
            updateButtons();
        }).bounds(left, row, 139, 20).build());
        refresh = addRenderableWidget(Button.builder(text("refresh"), button -> {
            if (details) SESSION.extend();
            else SESSION.open();
            updateButtons();
        }).bounds(left + 143, row, 139, 20).build());
        action = addRenderableWidget(Button.builder(text("connect"), button -> {
            if (!SESSION.code().isEmpty()) {
                Util.getPlatform().openUri(URI.create(HubClient.VERIFICATION_URI));
            } else if (SESSION.paired()) {
                SESSION.forget();
            } else {
                SESSION.start();
            }
            updateButtons();
        }).bounds(left, row + 25, 182, 20).build());
        back = addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(left + 186, row + 25, 96, 20).build());
        updateButtons();
    }

    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public void removed() {
        SESSION.close();
        displayed = null;
        look = null;
    }

    @Override
    public void tick() {
        SESSION.tick();
        updateButtons();
    }

    private void updateButtons() {
        if (SESSION.appearance() == null) {
            displayed = null;
            look = null;
        }
        if (!SESSION.paired()) details = false;
        boolean pending = !SESSION.code().isEmpty();
        action.active = SESSION.status() != HubSession.Status.REQUESTING;
        toggle.visible = toggle.active = refresh.visible = SESSION.paired() && !pending && action.active;
        refresh.active = details ? SESSION.canExtend() : SESSION.canRefresh();
        refresh.setMessage(text(details ? "extend" : "refresh"));
        toggle.setMessage(text(details ? "wardrobe" : "device"));
        cloud.active = inGame.active = !pending && action.active;
        action.setMessage(text(pending ? "open" : SESSION.paired() ? "forget" : "connect"));
        back.setMessage(Component.translatable(pending || !action.active ? "gui.cancel" : "gui.back"));
    }

    private HubWardrobePreview.Look currentLook() {
        if (displayed != SESSION.appearance()) {
            displayed = SESSION.appearance();
            look = displayed == null ? null : HubWardrobePreview.describe(displayed);
        }
        return look;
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
        if (!SESSION.code().isEmpty()) return message.append(" " + SESSION.code())
                .append(". ").append(text("checkDevices"));
        if (SESSION.paired()) {
            message.append(" ID " + SESSION.installationId());
            if (details) {
                if (SESSION.device() != null) {
                    message.append(" " + SESSION.device().name());
                    message.append(". ").append(text("revision", SESSION.device().revision()));
                    message.append(" " + String.join(", ", SESSION.device().scopes()));
                    message.append(". ").append(text("extendHint"));
                    for (String scope : HubClient.SCOPES) {
                        if (!SESSION.device().scopes().contains(scope)) message.append(" +" + scope);
                    }
                }
                return message.append(". ").append(text("revoke"));
            }
            if (currentLook() != null) {
                for (var label : look.labels()) message.append(". ").append(label);
            } else if (SESSION.status() == HubSession.Status.CONNECTED) {
                message.append(". ").append(text("noRead"));
            }
            return message;
        }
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
        graphics.drawCenteredString(font, statusText(), x, y - 74,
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
            graphics.drawCenteredString(font, "ID " + SESSION.installationId(), x, y - 62, 0xBDD2E7);
            if (details) {
                HubClient.Device device = SESSION.device();
                if (device != null) {
                    graphics.drawCenteredString(font, font.plainSubstrByWidth(device.name(), 270), x, y - 50, 0xFFFFFF);
                    graphics.drawCenteredString(font, text("revision", device.revision()), x, y - 38, 0xCCD4DF);
                    drawScopes(graphics, device, "appearance:", y - 23);
                    drawScopes(graphics, device, "presence:", y - 11);
                    drawScopes(graphics, device, "settings:", y + 1);
                    drawScopes(graphics, device, "relationship:", y + 13);
                }
                graphics.drawCenteredString(font, text("extendHint"), x, y + 30, 0xCCD4DF);
            } else if (currentLook() != null) {
                preview.draw(graphics, font, look, x, y, mouseX, mouseY);
            } else if (SESSION.status() == HubSession.Status.CONNECTED) {
                graphics.drawCenteredString(font, text("noRead"), x, y - 16, 0xFFFFFF);
                graphics.drawCenteredString(font, text("readHint"), x, y + 3, 0xCCD4DF);
            } else if (SESSION.status() != HubSession.Status.CHECKING) {
                graphics.drawCenteredString(font, text("unavailable"), x, y - 10, 0xCCD4DF);
            }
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
        String scopes = HubClient.SCOPES.stream().filter(scope -> scope.startsWith(prefix))
                .map(scope -> device.scopes().contains(scope) ? scope : "+" + scope)
                .collect(Collectors.joining("   "));
        graphics.drawCenteredString(font, scopes, width / 2, y, 0xDDEAFF);
    }
}
