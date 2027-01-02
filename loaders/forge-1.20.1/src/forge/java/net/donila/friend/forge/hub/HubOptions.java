package net.donila.friend.forge.hub;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import net.donila.friend.client.SettingsPanel;
import net.donila.friend.client.SpeechDisplay;
import net.donila.friend.glow.GlowSettings;
import net.minecraft.client.Minecraft;
import static net.donila.friend.forge.hub.HubPanel.*;

/** In-game and cloud controls share the editor's frame and draft. */
final class HubOptions {
    private boolean saved = true;
    private String selected = "", feedback = "", installation = "";
    private Double candidate;

    void clear() { selected = feedback = ""; candidate = null; }
    void tick() {
        if (!session().installationId().equals(installation)) {
            installation = session().installationId();
            clear();
        }
    }

    private String flag(boolean enabled) { return label(enabled ? "on" : "off"); }

    void game(SettingsPanel panel) {
        setting(panel, 0, "publish", () -> HubPresence.publish, () -> HubPresence.publish = !HubPresence.publish);
        setting(panel, 1, "name", () -> HubPresence.showName, () -> HubPresence.showName = !HubPresence.showName);
        setting(panel, 2, "watch", () -> HubPresence.watch, () -> HubPresence.watch = !HubPresence.watch);
        setting(panel, 3, "mini", () -> HubPresence.miniatures, () -> HubPresence.miniatures = !HubPresence.miniatures);
        setting(panel, 4, "tab", () -> HubPresence.icons, () -> HubPresence.icons = !HubPresence.icons);
        var server = Minecraft.getInstance().getCurrentServer();
        String key = server == null ? null : HubGameOptions.serverKey(server.ip);
        if (key != null) setting(panel, 5, "server", () -> !HubPresence.disabled.contains(key), () -> {
            if (HubPresence.disabled.add(key)) HubPresence.disconnect();
            else HubPresence.disabled.remove(key);
        });
    }

    private void setting(SettingsPanel p, int index, String key, BooleanSupplier value, Runnable toggle) {
        int step = (p.height() - 28) / 6;
        p.action(0, 27 + index * step, p.width(), step - 3, label(key, flag(value.getAsBoolean())), true, false, () -> {
            toggle.run();
            saved = HubGameOptions.save();
            p.refresh();
        });
    }

    void drawGame(SettingsPanel panel) {
        String key = !saved ? "unsaved" : session().paired()
                ? "presence." + HubPresence.status().name().toLowerCase(Locale.ROOT) : "status.ready";
        panel.wrap(2, 2, label(key), GOLD);
    }

    private void select(String action) {
        if (!selected.equals(action)) {
            selected = action;
            candidate = HubBond.offer();
            feedback = "confirm." + action;
            return;
        }
        var sync = HubCloud.memory();
        boolean queued = switch (action) {
            case "upload" -> {
                var patch = HubCloud.upload();
                yield patch != null && sync.save(patch);
            }
            case "discard" -> HubCloud.keepCloud(sync);
            default -> candidate != null && candidate.equals(HubBond.offer()) && HubBond.decide(action.equals("import"));
        };
        selected = "";
        feedback = queued ? "accepted" : "refused";
    }


    private boolean canChoose() { return HubBond.offer() != null && !HubBond.importing(); }
    private boolean canUpload() {
        return session().paired() && session().access().scopes().contains("settings:write")
                && !HubCloud.memory().problem().equals("conflict") && HubCloud.upload() != null;
    }
    private boolean canDiscard() {
        return session().paired() && (HubCloud.memory().problem().equals("conflict") || HubCloud.conflict());
    }
    String state() {
        return installation + "/" + canChoose() + "/" + canUpload() + "/" + canDiscard() + "/" + HubCloud.consent();
    }

    void cloud(SettingsPanel p) {
        int half = (p.width() - 4) / 2, y = p.height() - 66;
        p.action(0, y, half, 20, label("behavior", flag(HubCloud.consent())), true, false, () -> {
            clear();
            feedback = HubCloud.toggleBehavior() ? "soloOnly" : "unsaved";
            p.refresh();
        });
        action(p, half + 4, y, half, "upload", canUpload());
        action(p, 0, y + 23, half, "import", canChoose());
        action(p, half + 4, y + 23, half, "fresh", canChoose());
        action(p, 0, y + 46, p.width(), "discard", canDiscard());
    }
    private void action(SettingsPanel p, int x, int y, int w, String key, boolean enabled) {
        p.action(x, y, w, 20, label(selected.equals(key) ? "confirm" : key), enabled, selected.equals(key),
                () -> { select(key); p.refresh(); });
    }

    void drawCloud(SettingsPanel p) {
        var sync = session().paired() ? HubCloud.memory() : null;
        String state = sync == null ? label("status.ready") : !sync.problem().isEmpty()
                ? label("sync." + sync.problem()) : HubCloud.conflict() ? label("sync.conflict") : label("pending", sync.pending());
        p.wrap(1, 2, state, GOLD);
        int step = (p.height() - 110) / 4;
        p.line(22, label("speech", label("speech." + SpeechDisplay.where().name().toLowerCase(Locale.ROOT))), WHITE);
        p.line(22 + step, label("colors", GlowSettings.hex(GlowSettings.glow()), GlowSettings.hex(GlowSettings.marker())), WHITE);
        var bond = sync == null ? null : sync.relationship();
        p.line(22 + 2 * step, bond == null ? label("noBond") :
                label("bond", bond.friendship(), bond.trust(), bond.togetherSeconds()), MUTED);
        Double value = HubBond.offer();
        p.wrap(22 + 3 * step, 2, !feedback.isEmpty() ? label(feedback) : value == null ?
                label("soloOnly") : label("stored", value, HubBond.rounded(value)), feedback.isEmpty() ? GREEN : GOLD);
    }
}
