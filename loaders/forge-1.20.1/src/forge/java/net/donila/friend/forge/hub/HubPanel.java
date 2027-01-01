package net.donila.friend.forge.hub;

import java.net.URI;
import java.util.Locale;
import java.util.stream.Collectors;
import net.donila.friend.client.HubWardrobePreview;
import net.donila.friend.client.ModSettingsScreen;
import net.donila.friend.client.SettingsPanel;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The Hub tab of the native companion editor. */
@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT)
public final class HubPanel implements SettingsPanel.Page {
    static final int GOLD = 0xFFFFD664, WHITE = 0xFFFFF5DF, MUTED = 0xFFD4C8AB, GREEN = 0xFFA9E985;
    private static final HubSession SESSION = new HubSession(task -> Minecraft.getInstance().execute(task));
    static HubSession session() { return SESSION; }
    private final HubOptions options = new HubOptions();
    private HubClient.Appearance displayed;
    private HubWardrobePreview.Look look;
    private boolean details;
    private String controls;
    private enum Section { PROFILE, GAME, CLOUD }
    private Section section = Section.PROFILE;

    @SubscribeEvent
    public static void menu(ScreenEvent.Init.Pre event) {
        if (HubBinding.ENABLED && event.getScreen() instanceof ModSettingsScreen editor) {
            editor.installPage(new HubPanel(), false);
        }
    }

    static void open(Screen parent) {
        if (!HubBinding.ENABLED) return;
        var editor = new ModSettingsScreen(parent);
        editor.installPage(new HubPanel(), true);
        Minecraft.getInstance().setScreen(editor);
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("mcfriend.hub." + key, args);
    }
    static String label(String key, Object... args) { return text(key, args).getString(); }
    @Override public String title() { return label("title"); }
    @Override public void enter() {
        section = Section.PROFILE;
        details = false;
        SESSION.open();
    }
    @Override public void leave() {
        SESSION.close();
        displayed = null;
        look = null;
        options.clear();
    }

    private void switchTo(SettingsPanel panel, Section target) {
        if (section != target) {
            options.clear();
            if (target == Section.GAME) HubGameOptions.load();
            section = target;
            details = false;
            panel.refresh();
        }
    }

    private boolean pending() { return !SESSION.code().isEmpty() || SESSION.status() == HubSession.Status.REQUESTING; }
    private String state() {
        return SESSION.status() + "/" + SESSION.paired() + "/" + pending() + "/" + SESSION.canExtend()
                + "/" + SESSION.canRefresh() + "/" + (section == Section.CLOUD ? options.state() : "");
    }

    @Override public boolean tick() {
        SESSION.tick();
        if (!SESSION.paired()) details = false;
        options.tick();
        return !state().equals(controls);
    }

    @Override public void init(SettingsPanel panel) {
        controls = state();
        if (!pending()) {
            boolean game = section == Section.GAME;
            boolean cloud = section == Section.CLOUD;
            panel.footer(0, label(game ? "profile" : "game"), game,
                    () -> switchTo(panel, game ? Section.PROFILE : Section.GAME));
            panel.footer(1, label(cloud ? "profile" : "cloud"), cloud,
                    () -> switchTo(panel, cloud ? Section.PROFILE : Section.CLOUD));
        }
        panel.closeButton();
        if (section == Section.CLOUD) options.cloud(panel);
        else if (section == Section.GAME) options.game(panel);
        else {
            int w = panel.width(), bottom = panel.height(), half = (w - 4) / 2;
            if (SESSION.paired() && !pending()) {
                panel.action(0, bottom - 45, half, 20, label(details ? "wardrobe" : "device"), true, false,
                        () -> { details = !details; panel.refresh(); });
                panel.action(half + 4, bottom - 45, w - half - 4, 20, label(details ? "extend" : "refresh"),
                        details ? SESSION.canExtend() : SESSION.canRefresh(), true, () -> {
                            if (details) SESSION.extend();
                            else SESSION.open();
                            panel.refresh();
                        });
            }
            boolean code = !SESSION.code().isEmpty();
            panel.action(0, bottom - 21, w, 21, label(code ? "open" : SESSION.paired() ? "forget" : "connect"),
                    SESSION.status() != HubSession.Status.REQUESTING, code || !SESSION.paired(), () -> {
                        if (!SESSION.code().isEmpty()) Util.getPlatform().openUri(URI.create(HubClient.VERIFICATION_URI));
                        else if (SESSION.paired()) { SESSION.forget(); details = false; }
                        else SESSION.start();
                        panel.refresh();
                    });
        }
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
    public String narration() {
        return switch (section) {
            case GAME -> label("game");
            case CLOUD -> label("cloud");
            case PROFILE -> describe().getString();
        };
    }

    private Component describe() {
        var message = text("title").copy().append(". ").append(statusText());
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


    @Override public void draw(SettingsPanel panel) {
        var current = currentLook();
        if (current != null && current.skin() >= 0) panel.portrait(current.labels().get(0).getString(),
                current.skin(), current.scarf(), current.ears());
        else panel.draft();
        if (section == Section.GAME) { options.drawGame(panel); return; }
        if (section == Section.CLOUD) { options.drawCloud(panel); return; }

        int height = panel.height();
        panel.wrap(3, 2, statusText().getString(), SESSION.status() == HubSession.Status.CONNECTED ? GREEN : GOLD);
        if (!SESSION.code().isEmpty()) {
            panel.line(height / 4, HubClient.VERIFICATION_URI, WHITE);
            panel.line(height / 4 + 19, SESSION.code(), GOLD);
            panel.line(height / 4 + 36, label("expires", SESSION.secondsLeft()), MUTED);
        } else if (SESSION.paired()) {
            if (details) {
                HubClient.Device device = SESSION.device();
                if (device != null) {
                    panel.line(24, device.name() + " · " + label("revision", device.revision()), WHITE);
                    panel.line(36, "ID " + SESSION.installationId(), MUTED);
                    String[] groups = {"appearance:", "presence:", "settings:", "relationship:", "library:"};
                    for (int i = 0; i < groups.length; i++) {
                        String prefix = groups[i];
                        String values = HubClient.SCOPES.stream().filter(scope -> scope.startsWith(prefix))
                                .map(scope -> device.scopes().contains(scope) ? scope : "+" + scope)
                                .collect(Collectors.joining("   "));
                        panel.line(49 + i * Math.min(14, (height - 110) / 5), values, WHITE);
                    }
                    panel.line(height - 58, label("extendHint"), MUTED);
                }
            } else if (current != null) {
                var lines = current.labels();
                for (int i = 1; i < lines.size(); i++) {
                    panel.line(25 + (i - 1) * ((height - 74) / 5), lines.get(i).getString(), i == 1 ? GOLD : WHITE);
                }
            } else if (SESSION.status() == HubSession.Status.CONNECTED) {
                panel.wrap(41, 2, label("noRead"), WHITE);
                panel.wrap(67, 3, label("readHint"), MUTED);
            } else if (SESSION.status() != HubSession.Status.CHECKING) {
                panel.wrap(41, 3, label("unavailable"), MUTED);
            }
        } else {
            panel.wrap(29, 2, label("hint"), WHITE);
            panel.wrap(55, 2, label("permissions"), WHITE);
            panel.wrap(81, 2, label("memory"), MUTED);
        }
        if (showWarning()) panel.wrap(height - 49, 2, label("checkDevices"), GOLD);
    }
}
