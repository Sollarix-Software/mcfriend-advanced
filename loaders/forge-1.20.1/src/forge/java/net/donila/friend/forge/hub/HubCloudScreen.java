package net.donila.friend.forge.hub;

import java.util.Locale;
import net.donila.friend.client.SpeechDisplay;
import net.donila.friend.glow.GlowSettings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

final class HubCloudScreen extends Screen {
    private final Screen parent;
    private Button behavior, upload, trust, fresh, discard;
    private String selected = "";
    private String feedback = "";
    private String installation;
    private Double candidate;

    HubCloudScreen(Screen parent) {
        super(text("cloud"));
        this.parent = parent;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("mcfriend.hub." + key, args);
    }

    private Button add(String key, int x, int y, int w, Runnable press) {
        return addRenderableWidget(Button.builder(text(key), button -> {
            press.run();
            tick();
        }).bounds(width / 2 + x, height / 2 + y, w, 20).build());
    }

    @Override protected void init() {
        behavior = add("behavior", -140, 5, 138, () -> {
            selected = "";
            feedback = HubCloud.toggleBehavior() ? "soloOnly" : "unsaved";
        });
        upload = add("upload", 2, 5, 138, () -> select("upload"));
        trust = add("import", -140, 29, 138, () -> select("import"));
        fresh = add("fresh", 2, 29, 138, () -> select("fresh"));
        discard = add("discard", -140, 53, 280, () -> select("discard"));
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(width / 2 - 100, height / 2 + 79, 200, 20).build());
        tick();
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

    private void action(Button button, String key, boolean enabled) {
        button.active = enabled;
        button.setMessage(text(selected.equals(key) ? "confirm" : key));
    }

    @Override public void tick() {
        var session = HubLinkScreen.session();
        if (session.paired() && minecraft.level == null) session.tick();
        if (!session.installationId().equals(installation)) {
            installation = session.installationId();
            selected = feedback = "";
        }
        var sync = session.paired() ? HubCloud.memory() : null;
        behavior.setMessage(text("behavior", text(HubCloud.consent() ? "on" : "off")));
        boolean choose = HubBond.offer() != null && !HubBond.importing();
        action(trust, "import", choose);
        action(fresh, "fresh", choose);
        action(upload, "upload", sync != null && session.access().scopes().contains("settings:write")
                && !sync.problem().equals("conflict") && HubCloud.upload() != null);
        action(discard, "discard", sync != null && (sync.problem().equals("conflict") || HubCloud.conflict()));
    }

    @Override public void onClose() { minecraft.setScreen(parent); }

    private void line(GuiGraphics graphics, Component text, int offset, int color) {
        graphics.drawCenteredString(font, text, width / 2, height / 2 + offset, color);
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        int x = width / 2, y = height / 2;
        graphics.fill(x - 151, y - 110, x + 151, y + 108, 0xED141A22);
        graphics.fill(x - 151, y - 110, x + 151, y - 108, 0xFFFFB85B);
        line(graphics, title, -100, 0xFFFFFF);
        var sync = HubLinkScreen.session().paired() ? HubCloud.memory() : null;
        Component state = sync == null ? text("status.ready") : !sync.problem().isEmpty()
                ? text("sync." + sync.problem()) : HubCloud.conflict() ? text("sync.conflict") : text("pending", sync.pending());
        line(graphics, state, -85, 0xFFCF88);
        var speech = text("speech." + SpeechDisplay.where().name().toLowerCase(Locale.ROOT));
        line(graphics, text("speech", speech), -69, 0xDDEAFF);
        line(graphics, text("colors", GlowSettings.hex(GlowSettings.glow()), GlowSettings.hex(GlowSettings.marker())),
                -55, 0xDDEAFF);
        var bond = sync == null ? null : sync.relationship();
        if (bond != null) {
            line(graphics, text("bond", bond.friendship(), bond.trust(), bond.togetherSeconds()), -41, 0xFFFFFF);
        } else {
            line(graphics, text("noBond"), -41, 0xCCD4DF);
        }
        Double value = HubBond.offer();
        line(graphics, value == null ? text("soloOnly") : text("stored", value, HubBond.rounded(value)), -27, 0x90EEB1);
        if (!feedback.isEmpty() && !feedback.equals("soloOnly")) line(graphics, text(feedback), -13, 0xFFCF88);
        super.render(graphics, mouseX, mouseY, delta);
    }
}
