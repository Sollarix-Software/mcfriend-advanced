package net.donila.friend.client;

import net.donila.friend.client.SettingsFlow.View;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.donila.friend.client.glow.GlowConfigScreen;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.AiSettings;
import net.donila.friend.settings.BoryaPreferences;
import net.donila.friend.settings.IntegrationOptions;
import net.donila.friend.settings.Secrets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

@ClientOnly
public final class ModSettingsScreen extends SettingsBase {
    public static final int OPTIONS_GAP = 8;

    public static int optionsWidth(int width) {
        return Math.max(1, Math.min(150, width / 2 - OPTIONS_GAP));
    }

    public static Button.Builder optionsButton(Screen parent, int width, Button done) {
        int buttonWidth = optionsWidth(width);
        done.setWidth(buttonWidth);
        return Button.builder(Component.translatable("mcfriend.settings.title"),
            button -> Minecraft.getInstance().setScreen(new ModSettingsScreen(parent))).width(buttonWidth);
    }

    private final SettingsPanel panel;
    private EditBox companionName;

    public static void companionMode(boolean personal) {
        SettingsPanel.prompts.mode(personal);
    }

    static void companionAvailable(boolean unnamed) {
        SettingsPanel.prompts.profile(unnamed);
    }

    static void companionDisconnected() {
        SettingsPanel.prompts.disconnect();
    }

    void saveCompanion() {
        if (companionName != null) CompanionProfile.update(companionName.getValue(), panel.selectedSkin);
    }

    private final Screen parent;
    private final List<Caption> captions = new ArrayList<>();
    private ProviderPanel ai;

    public ModSettingsScreen(Screen parent) {
        this(parent, false, View.HUB);
    }

    private ModSettingsScreen(Screen parent, boolean onboarding) {
        this(parent, onboarding, onboarding ? View.WELCOME : View.HUB);
    }

    private ModSettingsScreen(Screen parent, boolean onboarding, View view) {
        super(Component.translatable("mcfriend.settings.title"));
        this.parent = parent;
        this.panel = new SettingsPanel(this, onRemoteServer(), onboarding, view);
    }

    /**
     * On someone else's server Borya reads the AI, behavior and integration settings from the server's own config,
     * so here only this computer's pages are shown.
     */
    private static boolean onRemoteServer() {
        Minecraft client = Minecraft.getInstance();
        return client.level != null && !client.hasSingleplayerServer();
    }

    public static void joined() {
        SettingsPanel.joined();
    }

    public static void openIfNeeded(Minecraft client) {
        View page = SettingsPanel.pending(client.player != null && client.screen == null);
        if (page != null) client.setScreen(new ModSettingsScreen(null, page == View.WELCOME, page));
    }

    @Override
    public void onClose() {
        panel.close();
    }

    @Override
    protected void init() {
        companionName = null;
        captions.clear();
        ai = null;
        reportLabels.clear();
        preview.clear();
        panel.init(this.width, this.height);
    }

    void action(int x, int y, int w, String key, Runnable action) {
        addPress(Component.translatable(key), button -> action.run(), x, y, w);
    }

    private final List<Consumer<GuiGraphics>> reportLabels = new ArrayList<>();
    private final List<FormattedCharSequence> preview = new ArrayList<>();

    ModSettingsScreen(Screen parent, String mark) {
        this(parent, false, View.REPORT);
        panel.report = new ReportPanel(this, mark, Minecraft.getInstance().level == null ? "menu"
            : panel.remote ? "server" : "singleplayer");
    }

    void openReport() {
        this.minecraft.setScreen(new ModSettingsScreen(this, ""));
    }

    void copyReport(String text) {
        this.minecraft.keyboardHandler.setClipboard(text);
    }

    @Override
    public void tick() {
        super.tick();
        if (panel.report != null) panel.report.tick();
    }

    int reportLabel(int y, String key, Object... args) {
        Component label = Component.translatable(key, args);
        reportLabels.add(graphics -> drawWrapped(graphics, label, y, 0xFFFFD966));
        return y + this.font.split(label, panel.innerW()).size() * ReportPanel.LINE_HEIGHT;
    }

    void reportField(int y, String key, int limit, String value, Consumer<String> edit) {
        Component label = Component.translatable(key);
        reportLabels.add(graphics -> graphics.drawString(this.font, label, panel.innerX(), y, 0xFFC8B48A));
        EditBox box = new EditBox(this.font, panel.innerX(), y + 10, panel.innerW(), 18, label);
        box.setMaxLength(limit);
        box.setValue(value);
        box.setResponder(edit);
        addRenderableWidget(box);
    }

    int wrapReport(BugReport report) {
        Component summary = Component.translatable("mcfriend.report.preview",
            Component.translatable(report.contextKey(), report.target, report.version),
            report.what, report.expected, report.steps);
        preview.addAll(this.font.split(summary, panel.innerW()));
        return preview.size();
    }

    private void drawReport(GuiGraphics graphics) {
        reportLabels.forEach(label -> label.accept(graphics));
        int y = panel.report.previewY;
        for (int i = panel.report.firstLine; i < panel.report.lastLine; i++) {
            graphics.drawString(this.font, preview.get(i), panel.innerX(), y, 0xFFE6D7B8);
            y += ReportPanel.LINE_HEIGHT;
        }
    }

    void openGuide() {
        if (this.minecraft != null) this.minecraft.setScreen(new ModSettingsScreen(this, true));
    }

    void openGlow() {
        if (this.minecraft != null) this.minecraft.setScreen(new net.donila.friend.client.glow.GlowConfigScreen(this));
    }

    void rebuildPanel() {
        rebuildWidgets();
    }

    void nameField(int x, int y, int w) {
        companionName = new EditBox(this.font, x, y, w, 20, Component.translatable("mcfriend.companion.name"));
        companionName.setMaxLength(CompanionLooks.MAX_NAME);
        companionName.setValue(CompanionProfile.name());
        companionName.setHint(CompanionProfile.displayName());
        addRenderableWidget(companionName);
    }

    void speechButton(int x, int y, int w) {
        addPress(speechLabel(), button -> {
            SettingsPanel.cycleSpeech();
            button.setMessage(speechLabel());
        }, x, y, w);
    }

    void cycleLocalSkin() {
        BoryaSkins.cycle();
    }

    void hearingButton(int x, int y, int w) {
        addHint(hearingLine(), button -> {
            BoryaPreferences.cycleHearing();
            button.setMessage(hearingLine());
        }, x, y, w, "mcfriend.settings.behavior.hearing.hint");
    }

    void integrationButton(int x, int y, int w, String id) {
        addPress(integrationLine(id), button -> {
            IntegrationOptions.toggle(id);
            button.setMessage(integrationLine(id));
        }, x, y, w);
    }

    void initAi() {
        int labels = labelWidth(ProviderPanel.Field.MODEL.label, ProviderPanel.Field.URL.label, ProviderPanel.Field.KEY.label);
        ai = new ProviderPanel(panel, this.minecraft.getSingleplayerServer(), false, panel.row, labels);
        Component name = ai.provider == null ? Component.translatable(ai.providerName(), AiSettings.providerId())
            : Component.translatable(ai.providerName());
        addPress(Component.translatable("mcfriend.settings.ai.provider", name), button -> ai.cycle(),
            panel.innerX(), panel.contentY, ai.providerWidth);
        addPress(line(ProviderPanel.ENABLED, ai.form.enabled()),
            button -> button.setMessage(line(ProviderPanel.ENABLED, ai.form.toggle())),
            ai.toggleX, ai.toggleY, ai.toggleWidth);

        for (ProviderPanel.Input input : ai.inputs) {
            Component label = Component.translatable(input.field.label);
            String value = ai.value(input.field);
            if (!input.editable) {
                captions.add(new Caption(input.labelX, input.labelY,
                    Component.translatable("mcfriend.settings.line", label, Component.literal(value))));
                continue;
            }
            captions.add(new Caption(input.labelX, input.labelY, label));
            EditBox box = input.field == ProviderPanel.Field.KEY
                ? new SecretBox(this.font, input.x, input.y, input.width, 20)
                : new EditBox(this.font, input.x, input.y, input.width, 20, label);
            box.setMaxLength(input.field.limit);
            box.setValue(value);
            box.setResponder(text -> ai.edit(input, text));
            addRenderableWidget(box);
        }
    }

    int toggle(int x, int y, int w, String nameKey, String hintKey, BooleanSupplier read, Runnable flip) {
        addHint(line(nameKey, read.getAsBoolean()), button -> {
            flip.run();
            button.setMessage(line(nameKey, read.getAsBoolean()));
        }, x, y, w, hintKey);
        return y + panel.row;
    }

    private void addPress(Component label, Button.OnPress press, int x, int y, int w) {
        addRenderableWidget(Button.builder(label, press).bounds(x, y, w, 20).build());
    }

    private void addHint(Component label, Button.OnPress press, int x, int y, int w, String hintKey) {
        addRenderableWidget(Button.builder(label, press)
            .bounds(x, y, w, 20)
            .tooltip(Tooltip.create(Component.translatable(hintKey)))
            .build());
    }

    private int labelWidth(String... keys) {
        int width = 48;
        for (String key : keys) {
            width = Math.max(width, this.font.width(Component.translatable(key)) + 8);
        }
        return Math.min(width, Math.max(48, panel.innerW() / 2));
    }

    void closeToParent() {
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.renderBackground(graphics, mouseX, mouseY, delta);
        drawPanel(graphics);
        if (panel.ruleY >= 0) {
            graphics.fill(panel.innerX(), panel.ruleY, panel.innerX() + panel.innerW(), panel.ruleY + 1, 0xFF5A4520);
        }
        drawHeader(graphics);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        prepareBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        for (Caption caption : captions) {
            graphics.drawString(this.font, caption.text, caption.x, caption.y, 0xFFC8B48A);
        }
        switch (panel.view) {
            case REPORT -> drawReport(graphics);
            case WELCOME -> drawWrapped(graphics, Component.translatable(panel.remote
                ? "mcfriend.settings.onboarding.welcome.server"
                : "mcfriend.settings.onboarding.welcome"), panel.contentY, 0xFFE6D7B8);
            case FINISH -> drawWrapped(graphics, Component.translatable("mcfriend.settings.onboarding.done"), panel.contentY, 0xFFE6D7B8);
            case AI -> {
                String statusKey = ai.status();
                if (!"mcfriend.settings.ai.off".equals(statusKey)) {
                    drawWrapped(graphics, Component.translatable(statusKey), ai.statusY, statusColor(statusKey));
                }
            }
            case INTEGRATIONS -> {
                if (panel.noteY >= 0) {
                    Component note = IntegrationOptions.available().isEmpty()
                        ? Component.translatable("mcfriend.settings.integration.none")
                        : Component.translatable("mcfriend.settings.integration.restart");
                    drawWrapped(graphics, note, Math.min(panel.noteY, panel.footerY - 24), 0xFFC8B48A);
                }
            }
            case HUB -> {
                if (panel.noteY >= 0) {
                    drawWrapped(graphics, Component.translatable("mcfriend.settings.server"), panel.noteY, 0xFFC8B48A);
                }
            }
            case APPEARANCE, BEHAVIOR -> {
            }
        }
    }

    private void drawPanel(GuiGraphics graphics) {
        int x1 = panel.panelX;
        int y1 = panel.panelY;
        int x2 = panel.panelX + panel.panelW;
        int y2 = panel.panelY + panel.panelH;
        graphics.fill(x1, y1, x2, y2, 0xF01B1409);
        graphics.fill(x1 + 1, y1 + 1, x2 - 1, y1 + SettingsPanel.HEADER, 0xFF24180C);
        graphics.fill(x1, y1, x2, y1 + 1, 0xFFC9A24A);
        graphics.fill(x1, y2 - 1, x2, y2, 0xFFC9A24A);
        graphics.fill(x1, y1, x1 + 1, y2, 0xFFC9A24A);
        graphics.fill(x2 - 1, y1, x2, y2, 0xFFC9A24A);
        graphics.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 2, 0xFF5A4520);
        graphics.fill(x1 + 1, y2 - 2, x2 - 1, y2 - 1, 0xFF5A4520);
        graphics.fill(x1 + 1, y1 + 1, x1 + 2, y2 - 1, 0xFF5A4520);
        graphics.fill(x2 - 2, y1 + 1, x2 - 1, y2 - 1, 0xFF5A4520);
        graphics.fill(x1 + 2, y1 + SettingsPanel.HEADER, x2 - 2, y1 + SettingsPanel.HEADER + 1, 0xFF5A4520);
    }

    private void drawHeader(GuiGraphics graphics) {
        int titleY = panel.panelY + 8;
        int stepW = 0;
        if (panel.onboarding) {
            Component step = Component.translatable("mcfriend.settings.step", panel.stepNumber(), panel.flow.count());
            stepW = this.font.width(step);
            graphics.drawString(this.font, step, panel.panelX + panel.panelW - SettingsPanel.PAD - stepW, titleY, 0xFFC8B48A);
        }
        graphics.drawString(this.font, header(), panel.panelX + SettingsPanel.PAD, titleY, 0xFFFFD966);
    }

    private int drawWrapped(GuiGraphics graphics, Component text, int y, int color) {
        int shown = y;
        int center = panel.panelX + panel.panelW / 2;
        for (FormattedCharSequence line : this.font.split(text, Math.max(40, panel.innerW()))) {
            graphics.drawCenteredString(this.font, line, center, shown, color);
            shown += 11;
        }
        return shown;
    }

    private Component header() {
        return Component.translatable(SettingsPanel.header(panel.view));
    }

    void addCoatButton(int x, int y, int w) {
        addPress(skinLabel(), button -> {
            panel.cycleSkin();
            button.setMessage(skinLabel());
        }, x, y, w);
    }

    private Component skinLabel() {
        return Component.translatable("mcfriend.settings.skin", BoryaSkins.byId(panel.selectedSkin).name());
    }

    private static Component speechLabel() {
        return Component.translatable(SettingsPanel.speechLabel());
    }

    private static Component hearingLine() {
        return Component.translatable("mcfriend.settings.behavior.hearing", BoryaPreferences.hearingText());
    }

    private static Component line(String nameKey, boolean on) {
        return Component.translatable("mcfriend.settings.line", Component.translatable(nameKey), onOff(on));
    }

    private static Component onOff(boolean on) {
        return Component.translatable(on ? "mcfriend.settings.on" : "mcfriend.settings.off");
    }

    private static Component integrationLine(String id) {
        return Component.translatable("mcfriend.settings.line", integrationName(id), onOff(IntegrationOptions.enabled(id)));
    }

    private static Component integrationName(String id) {
        if ("thebrokenscript".equals(id)) return Component.literal("The Broken Script");
        return Component.translatable(SettingsPanel.integrationName(id));
    }

    private static int statusColor(String key) {
        if ("mcfriend.settings.ai.ok".equals(key)) return 0x55FF55;
        if ("mcfriend.settings.ai.off".equals(key)) return 0xFFCC55;
        return 0xFF5555;
    }

    private static final class Caption {
        private final int x;
        private final int y;
        private final Component text;

        private Caption(int x, int y, Component text) {
            this.x = x;
            this.y = y;
            this.text = text;
        }
    }

    private static final class SecretBox extends EditBox {
        private SecretBox(Font font, int x, int y, int width, int height) {
            super(font, x, y, width, height, Component.translatable("mcfriend.settings.ai.key"));
            setMaxLength(512);
            setFormatter((text, offset) -> FormattedCharSequence.forward(Secrets.mask(text == null ? "" : text), Style.EMPTY));
        }

        @Override
        protected MutableComponent createNarrationMessage() {
            return Component.translatable("mcfriend.settings.ai.key");
        }
    }
}
