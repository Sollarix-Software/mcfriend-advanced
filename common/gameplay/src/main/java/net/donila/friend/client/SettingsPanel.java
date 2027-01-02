package net.donila.friend.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.donila.friend.client.SettingsFlow.View;
import net.donila.friend.client.glow.GlowPalette;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.entity.EarStyle;
import net.donila.friend.glow.GlowSettings;
import net.donila.friend.mind.Settings;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.AiSettings;
import net.donila.friend.settings.IntegrationOptions;
import net.donila.friend.settings.SettingsFile;
import static net.donila.friend.client.SettingsArt.*;

/** One draft survives tab changes and resize. Only the Save button writes to disk. */
@ClientOnly
public final class SettingsPanel {
    /** Optional loader page. The shared editor still owns its draft, frame and input focus. */
    public interface Page {
        String title();
        void enter();
        void leave();
        void init(SettingsPanel panel);
        void draw(SettingsPanel panel);
        boolean tick();
        String narration();
    }

    Page page;
    boolean showingPage;
    private static final String[] PAGES = {"speech", "glow", "behavior", "ai", "integrations", "guide"};
    private static final String[] POSITIONS = {"head", "inventory", "both", "chat"};
    private final ModSettingsScreen ui;
    private final SettingsArt art;
    private final SettingsFlow flow = CompanionProfile.draft();
    private final ProviderPanel ai = new ProviderPanel();
    private final List<Runnable> paint = new ArrayList<>();
    private final List<String> integrations = IntegrationOptions.available();
    private final Map<String, Boolean> switches = new HashMap<>();
    private final GlowPalette palette = new GlowPalette(GlowSettings.glow(), GlowSettings.marker(), (g, m) -> {});
    private SpeechDisplay.Where speech = SpeechDisplay.where();
    private double hearing = Settings.get().hearingRange;
    private final boolean[] flags = {Settings.get().explain, Settings.get().showPaths, Settings.get().lay, Settings.get().reactToHits};
    private boolean behaviorChanged;
    private int integrationPage, guidePage;
    private int x, y, w, h, top, left, split, right, pane, bottom, body;
    private float rotation = -32;
    private boolean dragging, zoom;
    private int expression;
    private String error, hint;

    SettingsPanel(ModSettingsScreen screen) {
        ui = screen;
        art = new SettingsArt(ui);
        for (String id : integrations) switches.put(id, IntegrationOptions.enabled(id));
    }

    void init(int width, int height) {
        paint.clear();
        dragging = false;
        w = Math.min(420, width - 8);
        h = Math.min(276, height - 8);
        x = (width - w) / 2;
        y = (height - h) / 2;
        top = y + 36;
        bottom = y + h - 40;
        body = bottom - top;
        left = x + 11;
        split = left + (w - 22) * (showingPage ? 34 : flow.view == View.APPEARANCE ? 38 : 32) / 100;
        right = split + 10;
        pane = x + w - 11 - right;
        int third = (w - 34) / 3;
        int half = page == null ? (w - 26) / 2 : (w - 30) / 3;
        boolean dressing = flow.view == View.APPEARANCE;
        tab(left, half, tr("title"), 0, !showingPage && dressing, () -> open(View.APPEARANCE));
        tab(left + half + 4, half, tr("settings"), 1, !showingPage && !dressing, () -> open(flow.settings()));
        if (page != null) {
            tab(left + 2 * (half + 4), w - 30 - 2 * half, page.title(), 2, showingPage, () -> {
                if (!showingPage) {
                    showingPage = true;
                    error = null;
                    page.enter();
                    ui.rebuildPanel();
                }
            });
        }
        if (showingPage) {
            page.init(this);
            return;
        }
        if (dressing) appearance();
        else {
            int stride = (body + 3) / PAGES.length;
            for (int i = 0; i < PAGES.length; i++) {
                View target = View.values()[i + 1];
                button(left, top + i * stride, split - left, stride - 3, tr(PAGES[i]), flow.view == target, () -> open(target));
            }
            switch (flow.view) {
                case SPEECH: speech(); break;
                case GLOW: glow(); break;
                case BEHAVIOR: behavior(); break;
                case AI: provider(); break;
                case INTEGRATIONS: integrations(); break;
                case GUIDE: guide(); break;
                default: break;
            }
        }
        int footer = y + h - 29;
        if (dressing) button(left, footer, third, 20, tr("reset"), false, () -> {
            flow.reset();
            expression = EarStyle.IDLE;
            zoom = false;
            open(View.APPEARANCE);
        });
        button(left + third + 6, footer, third, 20, ui.tr("gui.cancel"), false, ui::onClose);
        control(left + 2 * (third + 6), footer, third, 20, () -> tr("save"), () -> false, true, null, this::save);
    }

    private void open(View page) {
        leavePage();
        error = null;
        flow.open(page);
        ui.rebuildPanel();
    }

    void leavePage() {
        if (showingPage) page.leave();
        showingPage = false;
    }

    public void refresh() { ui.rebuildPanel(); }
    public int width() { return pane; }
    public int height() { return body; }
    public void line(int row, String text, int color) { art.center(text, right, top + row, pane, color); }
    public void wrap(int row, int lines, String text, int color) {
        ui.wrap(text, right, top + row, pane, lines, color);
    }
    public void portrait(String label, int skin, int scarf, int ears) {
        ui.preview(left, top, split - left, body, skin, scarf, rotation, ears, EarStyle.IDLE, false);
        art.tag(label, left, top + 5, split - left);
    }
    public void draft() { portrait(name(), flow.skin, flow.scarf, flow.ears); }

    public void action(int dx, int dy, int width, int height, String label, boolean enabled, boolean primary, Runnable press) {
        if (enabled) {
            control(right + dx, top + dy, width, height, () -> label, () -> false, primary, null, press);
        } else {
            paint.add(() -> {
                art.button(right + dx, top + dy, width, height, label, false, false, false);
                ui.rect(right + dx, top + dy, width, height, 0x88000000);
            });
        }
    }

    public void footer(int index, String label, boolean selected, Runnable press) {
        int third = (w - 34) / 3;
        button(left + index * (third + 6), bottom + 11, third, 20, label, selected, press);
    }
    public void closeButton() { footer(2, ui.tr("gui.back"), false, ui::onClose); }

    void background() { art.frame(x, y, w, h); }

    void draw(int mouseX, int mouseY) {
        hint = null;
        if (showingPage) page.draw(this);
        for (Runnable layer : paint) layer.run();
        if (error != null) art.tag(ui.tr(error), x + 6, bottom - 10, w - 12);
        if (hint != null) ui.hint(hint, mouseX, mouseY);
    }

    private String tr(String key) { return ui.tr("mcfriend.menu." + key); }

    private void tab(int at, int width, String label, int profile, boolean active, Runnable select) {
        BooleanSupplier hover = ui.button(at, y + 9, width, 22, label, select);
        paint.add(() -> art.tab(at, y + 9, width, label, profile, active, hover.getAsBoolean()));
    }

    private void button(int x, int y, int w, int h, String label, boolean selected, Runnable press) {
        control(x, y, w, h, () -> label, () -> selected, false, null, press);
    }

    private void control(int x, int y, int w, int h, Supplier<String> label, BooleanSupplier selected,
                         boolean primary, String tip, Runnable press) {
        BooleanSupplier hover = ui.button(x, y, w, h, label.get(), press);
        paint.add(() -> {
            String text = label.get();
            art.button(x, y, w, h, text, hover.getAsBoolean(), selected.getAsBoolean(), primary);
            if (hover.getAsBoolean() && (tip != null || ui.measure(text) > w - 6)) hint = tip == null ? text : tip;
        });
    }

    private void title(int at, String label, Supplier<String> selected) {
        paint.add(() -> {
            ui.text(label, right, at, WHITE);
            String value = ui.fit(selected.get(), pane - ui.measure(label) - 6);
            ui.text(value, right + pane - ui.measure(value), at, GOLD);
        });
    }

    private String name() {
        String cleaned = CompanionLooks.strip(flow.name);
        return cleaned.isEmpty() ? ui.tr("entity.mcfriend.borya") : cleaned;
    }

    private String scarfName(int index) {
        return index < 0 ? tr("none") : ui.tr("color.minecraft." + CompanionLooks.scarf(index));
    }

    private void appearance() {
        int preview = split - left;
        paint.add(() -> {
            ui.preview(left, top, preview, body - 14, flow.skin, flow.scarf, rotation, flow.ears, expression, zoom);
            art.tag(name(), left, top + 5, preview);
        });
        button(left + 4, bottom - 22, 18, 18, "◀", false, () -> rotation -= 30);
        button(split - 22, bottom - 22, 18, 18, "▶", false, () -> rotation += 30);
        control(left + 25, bottom - 22, preview - 50, 18, () -> ui.tr("mcfriend.ears.mood." + expression),
            () -> false, false, null, () -> expression = (expression + 1) % EarStyle.EXPRESSIONS);
        control(right, bottom - 18, pane - 42, 18,
            () -> ui.tr("mcfriend.ears.shape", ui.tr("mcfriend.ears." + EarStyle.shape(flow.ears))),
            () -> false, false, null, () -> flow.ears(EarStyle.encode(
                (EarStyle.shape(flow.ears) + 1) % EarStyle.COUNT, EarStyle.moving(flow.ears))));
        control(right + pane - 39, bottom - 18, 18, 18, () -> EarStyle.moving(flow.ears) ? "▶" : "Ⅱ",
            () -> EarStyle.moving(flow.ears), false, ui.tr(EarStyle.moving(flow.ears)
                ? "mcfriend.ears.moving" : "mcfriend.ears.still"), () -> {
                flow.ears(EarStyle.encode(EarStyle.shape(flow.ears), !EarStyle.moving(flow.ears)));
                open(View.APPEARANCE);
            });
        control(right + pane - 18, bottom - 18, 18, 18, () -> zoom ? "−" : "+",
            () -> zoom, false, ui.tr(zoom ? "mcfriend.ears.full" : "mcfriend.ears.zoom"), () -> {
                zoom = !zoom;
                open(View.APPEARANCE);
            });
        title(top + 1, tr("name"), () -> flow.name.codePointCount(0, flow.name.length()) + "/24");
        ui.field(right, top + 13, pane, 18, tr("name"), flow.name, 48, false, true, flow::rename);

        int gap = 3;
        int minRemove = 0;
        for (String word : tr("none").split(" ")) minRemove = Math.max(minRemove, ui.measure(word) + 6);
        int size = Math.min(Math.min((pane - 5 * gap) / 6, (pane - 5 * gap - minRemove) / 5), (body - 95) / 3);
        int removeWidth = Math.max(size, minRemove);
        int step = (pane - removeWidth) / 5;
        int skins = top + 49;
        int scarves = bottom - 21 - size * 2 - gap;
        title(skins - 12, tr("skin"), () -> ui.tr(LocalCoats.label(flow.skin)));
        title(scarves - 12, tr("scarf"), () -> scarfName(flow.scarf));
        for (int i = 0; i < CompanionLooks.SKINS; i++) {
            int index = i, dx = right + (pane - size) * i / 5;
            String label = ui.tr(LocalCoats.label(index));
            BooleanSupplier focus = ui.button(dx, skins, size, size, label, () -> flow.skin(index));
            paint.add(() -> {
                art.slot(dx, skins, size, size, index == flow.skin, focus.getAsBoolean());
                ui.head(index, dx + 4, skins + 4, size - 8);
                if (focus.getAsBoolean() && index != flow.skin) hint = label;
            });
        }
        for (int i = 0; i < CompanionLooks.scarfCount(); i++) {
            int index = i, dx = right + step * (i % 5), dy = scarves + (i / 5) * (size + gap);
            String label = scarfName(index);
            BooleanSupplier focus = ui.button(dx, dy, size, size, label, () -> flow.scarf(index));
            paint.add(() -> {
                art.slot(dx, dy, size, size, index == flow.scarf, focus.getAsBoolean());
                art.scarf(dx, dy, size, WOOL[index]);
                if (index == flow.scarf) art.mark(dx + size - 11, dy + size - 11, false);
                if (focus.getAsBoolean() && index != flow.scarf) hint = label;
            });
        }
        int dx = right + pane - removeWidth;
        BooleanSupplier remove = ui.button(dx, scarves, removeWidth, size * 2 + gap, tr("none"), () -> flow.scarf(-1));
        paint.add(() -> {
            art.slot(dx, scarves, removeWidth, 2 * size + gap, flow.scarf == -1, remove.getAsBoolean());
            art.scarf(dx + (removeWidth - size) / 2, scarves, size, 0x85858A);
            art.mark(dx + (removeWidth - 8) / 2, scarves + (size - 8) / 2, true);
            ui.wrap(tr("none"), dx + 1, scarves + size, removeWidth - 2, 2, WHITE);
        });
    }

    boolean startDrag(double mx, double my) {
        dragging = (showingPage || flow.view == View.APPEARANCE) && mx >= left && mx < split && my >= top && my < bottom - 22;
        return dragging;
    }

    boolean drag(double dx) {
        if (dragging) rotation = (rotation + (float)dx * 2) % 360;
        return dragging;
    }

    void stopDrag() { dragging = false; }

    private void speech() {
        int height = body - 69;
        paint.add(() -> {
            art.center(tr("where"), right, top + 2, pane, WHITE);
            ui.preview(right, top + 15, pane, height, flow.skin, flow.scarf, -12, flow.ears, EarStyle.IDLE, false);
            String example = tr("example");
            if (speech == SpeechDisplay.Where.ABOVE_HEAD || speech == SpeechDisplay.Where.AND_THERE_AND_THERE)
                art.tag(example, right, top + 18, pane);
            if (speech == SpeechDisplay.Where.ABOVE_HEAD) return;
            art.tag(speech == SpeechDisplay.Where.CHAT ? "<" + name() + "> " + example : example,
                right, top + height - 3, pane);
        });
        int half = (pane - 4) / 2;
        for (int i = 0; i < POSITIONS.length; i++) {
            SpeechDisplay.Where position = SpeechDisplay.Where.values()[i];
            String label = tr(POSITIONS[i]);
            control(right + i % 2 * (half + 4), bottom - 48 + i / 2 * 26, half, 22,
                () -> label, () -> speech == position, false, null, () -> speech = position);
        }
    }

    private void glow() {
        int group = (body - 22) / 2, row = (group - 13) / 3;
        for (int i = 0; i < 2; i++) {
            int at = top + i * group;
            boolean marker = i == 1;
            paint.add(() -> {
                int rgb = marker ? palette.markerColor() : palette.glowColor();
                ui.text(tr(marker ? "marker" : "glow") + "  #" + GlowSettings.hex(rgb), right, at, WHITE);
                ui.rect(right + pane - 13, at, 13, 9, 0xFF000000 | rgb);
            });
            for (int j = 0; j < 3; j++) {
                int index = i * 3 + j;
                int value = ((marker ? palette.markerColor() : palette.glowColor()) >> ((2 - j) * 8)) & 255;
                ui.slider(right, at + 11 + row * j, pane, row - 1, "RGB".substring(j, j + 1), value, v -> palette.change(index, v));
            }
        }
        button(right, bottom - 19, pane, 19, tr("reset"), false, () -> { palette.reset(); open(View.GLOW); });
    }

    private String toggle(String label, boolean on) {
        return ui.tr("mcfriend.settings.line", label, ui.tr(on ? "mcfriend.settings.on" : "mcfriend.settings.off"));
    }

    private void behavior() {
        int row = Math.min(30, body / 5);
        control(right, top, pane, row - 3, () -> ui.tr("mcfriend.settings.behavior.hearing", (int)hearing),
            () -> false, false, ui.tr("mcfriend.settings.behavior.hearing.hint"), () -> {
                hearing = hearing < 4 ? 4 : hearing < 8 ? 8 : hearing < 16 ? 16 : hearing < 32 ? 32 : hearing < 64 ? 64 : 4;
                behaviorChanged = true;
            });
        String[] keys = {"explain", "paths", "lay", "hits"};
        for (int i = 0; i < keys.length; i++) {
            int index = i;
            String key = "mcfriend.settings.behavior." + keys[i];
            control(right, top + (i + 1) * row, pane, row - 3, () -> toggle(ui.tr(key), flags[index]),
                () -> flags[index], false, ui.tr(key + ".hint"), () -> {
                    flags[index] = !flags[index];
                    behaviorChanged = true;
                });
        }
    }

    private void integrations() {
        int count = 5, offset = integrationPage * count;
        int row = (body - 46) / count;
        for (int i = offset; i < Math.min(offset + count, integrations.size()); i++) {
            String id = integrations.get(i);
            String label = id.equals("thebrokenscript") ? "The Broken Script" : ui.tr(integrationName(id));
            control(right, top + (i - offset) * row, pane, row - 2, () -> toggle(label, switches.get(id)),
                () -> switches.get(id), false, null, () -> switches.put(id, !switches.get(id)));
        }
        paint.add(() -> ui.wrap(ui.tr("mcfriend.settings.integration." + (integrations.isEmpty() ? "none" : "restart")),
            right, top + count * row, pane, 2, MUTED));
        if (integrations.size() > count) {
            int pages = (integrations.size() + count - 1) / count;
            button(right, bottom - 20, pane, 20, tr("next") + "   " + (integrationPage + 1) + "/" + pages, false, () -> {
                integrationPage = (integrationPage + 1) % pages;
                open(View.INTEGRATIONS);
            });
        }
    }

    private void provider() {
        int row = Math.min(24, (body - 40) / 6);
        int label = Math.min(55, pane / 3);
        String provider = ai.provider == null ? AiSettings.providerId() : ui.tr("mcfriend.settings.ai.provider." + ai.provider.id());
        button(right, top, pane, row - 1, ui.tr("mcfriend.settings.ai.provider", provider), false,
            () -> { ai.cycle(); open(View.AI); });
        input("model", right, top + row, pane, row, label, ai.model, 128, v -> ai.model = v);
        if (ai.provider != null && ai.provider.editsUrl())
            input("url", right, top + row * 2, pane, row, label, ai.url, 512, v -> ai.url = v);
        else paint.add(() -> ui.text(ui.fit(ai.url, pane), right, top + row * 2 + 4, MUTED));
        if (ai.provider != null && ai.provider.usesKey())
            input("key", right, top + row * 3, pane, row, label, ai.key(), 512, ai::key);
        int third = (pane - 6) / 3;
        int numbers = top + row * 4 + 11;
        input("temperature", right, numbers, third, row, 0, ai.temperature, 12, v -> ai.temperature = v);
        input("tokens", right + third + 3, numbers, third, row, 0, ai.tokens, 6, v -> ai.tokens = v);
        input("timeout", right + 2 * (third + 3), numbers, third, row, 0, ai.timeout, 4, v -> ai.timeout = v);
        control(right, numbers + row + 1, pane, row - 1, () -> toggle(tr("legacyAi"), ai.enabled),
            () -> ai.enabled, false, tr("legacyHint"), () -> {
                ai.enabled = !ai.enabled;
                ai.legacyChanged = true;
            });
        paint.add(() -> {
            String status = ai.status();
            boolean valid = status.endsWith(".ok");
            ui.wrap(valid ? tr("aiHint") : ui.tr(status), right, numbers + 2 * row + 2, pane, 3,
                valid ? MUTED : 0xFFFF8888);
        });
    }

    private void input(String id, int x, int y, int width, int row, int label, String value, int limit, Consumer<String> edit) {
        String title = ui.tr("mcfriend.settings.ai." + id);
        paint.add(() -> ui.text(ui.fit(title, label > 0 ? label - 2 : width), x, y + (label > 0 ? 5 : -10), WHITE));
        ui.field(x + label, y + 1, width - label, row - 3, title, value == null ? "" : value, limit,
            id.equals("key"), false, text -> { edit.accept(text); ai.dirty = true; error = null; });
    }

    private void guide() {
        paint.add(() -> {
            int size = Math.min(38, body / 4);
            ui.head(flow.skin, right + (pane - size) / 2, top + 3, size);
            art.center((guidePage + 1) + " / 4", right, top + size + 8, pane, GOLD);
            ui.wrap(tr("guide" + guidePage), right, top + size + 23, pane, (body - size - 48) / 10, WHITE);
        });
        int half = (pane - 4) / 2;
        if (guidePage > 0) button(right, bottom - 20, half, 20, ui.tr("mcfriend.settings.back"), false,
            () -> { guidePage--; open(View.GUIDE); });
        button(right + half + 4, bottom - 20, half, 20, guidePage == 3 ? ui.tr("gui.done") : tr("next"), false, () -> {
            guidePage = (guidePage + 1) % 4;
            open(guidePage == 0 ? View.SPEECH : View.GUIDE);
        });
    }

    private void save() {
        if (!CompanionLooks.valid(flow.name, flow.skin, flow.scarf)) {
            open(View.APPEARANCE);
            error = "mcfriend.menu.invalid";
            return;
        }
        if (ai.dirty && !ai.status().endsWith(".ok")) {
            open(View.AI);
            return;
        }
        Map<String, String> changes = new HashMap<>();
        if (flow.saveProfile()) changes.putAll(flow.values());
        if (speech != SpeechDisplay.where()) changes.put("speech.position", speech.name());
        boolean colors = palette.glowColor() != GlowSettings.glow() || palette.markerColor() != GlowSettings.marker();
        if (colors) changes.put("glow.colors", GlowSettings.hex(palette.glowColor()) + "," + GlowSettings.hex(palette.markerColor()));
        if (!changes.isEmpty() && !SettingsFile.client().setAll(changes)) {
            error = "mcfriend.menu.failed";
            return;
        }
        if (colors) GlowSettings.load();
        if (speech != SpeechDisplay.where()) SpeechDisplay.loadSettings();
        if (behaviorChanged || ai.dirty || ai.legacyChanged) {
            Settings settings = Settings.get();
            settings.hearingRange = hearing;
            settings.explain = flags[0];
            settings.showPaths = flags[1];
            settings.lay = flags[2];
            settings.reactToHits = flags[3];
            ai.apply(settings);
            settings.save();
        }
        for (String id : integrations) if (IntegrationOptions.enabled(id) != switches.get(id)) IntegrationOptions.toggle(id);
        ui.onClose();
    }

    static String integrationName(String id) {
        switch (id) {
            case "carryon":
                return "mcfriend.settings.integration.carryon";
            case "farmersdelight":
                return "mcfriend.settings.integration.delight";
            case "dynamictrees":
                return "mcfriend.settings.integration.dynamictrees";
            case "exposure":
                return "mcfriend.settings.integration.exposure";
            case "handlight":
                return "mcfriend.settings.integration.handlight";
            case "emotecraft":
                return "mcfriend.settings.integration.emotecraft";
            case "patpat":
                return "mcfriend.settings.integration.patpat";
            case "pingwheel":
                return "mcfriend.settings.integration.pingwheel";
            case "playerrevive":
                return "mcfriend.settings.integration.playerrevive";
            case "gravestone":
                return "mcfriend.settings.integration.gravestone";
            case "corpse":
                return "mcfriend.settings.integration.corpse";
            case "toughasnails":
                return "mcfriend.settings.integration.toughasnails";
            case "jade":
                return "mcfriend.settings.integration.jade";
            case "wthit":
                return "mcfriend.settings.integration.wthit";
            default:
                return "mcfriend.settings.integration.none";
        }
    }
}
