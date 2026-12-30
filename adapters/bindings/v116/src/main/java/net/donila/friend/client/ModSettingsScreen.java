package net.donila.friend.client;

import net.donila.friend.client.SettingsFlow.View;
import net.donila.friend.settings.AiSettings;
import net.donila.friend.settings.Secrets;
import net.minecraft.client.gui.widget.TextFieldWidget;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.BoryaPreferences;
import net.donila.friend.settings.IntegrationOptions;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

/**
 * Settings and first-join introduction on 1.16.5.
 */
@ClientOnly
public final class ModSettingsScreen extends Screen {
    private net.donila.friend.entity.BoryaEntity preview;
    private final SettingsPanel panel;
    private net.minecraft.client.gui.widget.TextFieldWidget companionName;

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
        if (panel.draft != null) panel.draft.save(panel.selectedSkin);
    }

    private final Screen parent;
    private final List<ButtonWidget> hinted = new ArrayList<ButtonWidget>();
    private final List<Text> hintText = new ArrayList<Text>();

    public ModSettingsScreen(Screen parent) {
        this(parent, false, View.HUB);
    }

    private ModSettingsScreen(Screen parent, boolean onboarding) {
        this(parent, onboarding, onboarding ? View.WELCOME : View.HUB);
    }

    private ModSettingsScreen(Screen parent, boolean onboarding, View view) {
        super(new TranslatableText("mcfriend.settings.title"));
        this.parent = parent;
        this.panel = new SettingsPanel(this, onRemoteServer(), onboarding, view);
    }

    /**
     * On someone else's server Borya reads the behavior and integration settings from the server's own config,
     * so here only this computer's pages are shown.
     */
    private static boolean onRemoteServer() {
        MinecraftClient client = MinecraftClient.getInstance();
        return client.world != null && !client.isInSingleplayer();
    }

    public static void joined() {
        SettingsPanel.joined();
    }

    public static void openIfNeeded(MinecraftClient client) {
        View page = SettingsPanel.pending(client.player != null && client.currentScreen == null);
        if (page != null) client.openScreen(new ModSettingsScreen(null, page == View.WELCOME, page));
    }

    @Override
    public void onClose() {
        panel.close();
    }

    @Override
    protected void init() {
        companionName = null;
        hinted.clear();
        hintText.clear();
        panel.init(this.width, this.height);
    }

    void action(int x, int y, int w, String key, Runnable action) {
        addButton(new ButtonWidget(x, y, w, 20, new TranslatableText(key), button -> action.run()));
    }

    void openGuide() {
        if (this.client != null) this.client.openScreen(new ModSettingsScreen(this, true));
    }

    void openGlow() {
        if (this.client != null) this.client.openScreen(new net.donila.friend.client.glow.GlowConfigScreen(this));
    }

    void rebuildPanel() {
        if (this.client != null) this.init(this.client, this.width, this.height);
    }

    void nameField(int x, int y, int w) {
        companionName = new net.minecraft.client.gui.widget.TextFieldWidget(textRenderer, x, y, w, 20,
            new TranslatableText("mcfriend.companion.name"));
        companionName.setMaxLength(24);
        companionName.setText(panel.draft.name);
        companionName.setSuggestion(companionName.getText().isEmpty() ? CompanionProfile.displayName().getString() : null);
        companionName.setChangedListener(value -> {
            panel.draft.name = value;
            companionName.setSuggestion(value.isEmpty() ? CompanionProfile.displayName().getString() : null);
        });
        addButton(companionName);
    }

    void readOnly(int x, int y, int w) {
        addButton(new ButtonWidget(x, y, w, 20, new TranslatableText("mcfriend.ears.read_only"), b -> {})).active = false;
    }

    void appearanceControl(int x, int y, int w, AppearanceDraft.Control control) {
        addButton(new ButtonWidget(x, y, w, 20, appearanceLabel(control), button -> {
            panel.draft.change(control);
            button.setMessage(appearanceLabel(control));
        }));
    }

    private Text appearanceLabel(AppearanceDraft.Control control) {
        Text value = new TranslatableText(panel.draft.key(control));
        String format = panel.draft.format(control);
        return format == null ? value : new TranslatableText(format, value);
    }

    private void drawPreview(MatrixStack graphics, int mouseX, int mouseY) {
        if (panel.draft == null || client == null || client.world == null) return;
        if (preview == null || preview.getEntityWorld() != client.world) {
            preview = net.donila.friend.entity.ModEntities.BORYA.create(client.world);
        }
        if (preview == null) return;
        panel.draft.show(preview, panel.selectedSkin);
        int x = panel.innerX(), y = panel.contentY, w = panel.previewWidth, h = panel.row * 5 - 3;
        int size = panel.portraitScale();
        fill(graphics, x, y, x + w, y + h, 0xFF100D0A);
        double scale = client.getWindow().getScaleFactor();
        int bottom = client.getWindow().getFramebufferHeight() - (int)((y + h) * scale);
        com.mojang.blaze3d.systems.RenderSystem.enableScissor((int)(x * scale), bottom, (int)(w * scale), (int)(h * scale));
        try {
            int feet = panel.draft.closeUp ? y + Math.round(2.16F * size) : y + h - 4;
            net.minecraft.client.gui.screen.ingame.InventoryScreen.drawEntity(x + w / 2, feet, size,
                x + w / 2 - mouseX, y + h / 2 - mouseY, preview);
        } finally {
            com.mojang.blaze3d.systems.RenderSystem.disableScissor();
        }
    }

    void speechButton(int x, int y, int w) {
        addButton(new ButtonWidget(x, y, w, 20, speechLabel(), button -> {
            SettingsPanel.cycleSpeech();
            button.setMessage(speechLabel());
        }));
    }

    void cycleLocalSkin() {
        BoryaSkin.cycle();
    }

    void hearingButton(int x, int y, int w) {
        rememberHint(new ButtonWidget(x, y, w, 20, hearingLine(), button -> {
            BoryaPreferences.cycleHearing();
            button.setMessage(hearingLine());
        }), "mcfriend.settings.behavior.hearing.hint");
    }

    void integrationButton(int x, int y, int w, String id) {
        addButton(new ButtonWidget(x, y, w, 20, integrationLine(id), button -> {
            IntegrationOptions.toggle(id);
            button.setMessage(integrationLine(id));
        }));
    }

    private ProviderPanel ai;

    void initAi() {
        ai = new ProviderPanel(panel, client.getServer(), true, height < 265 ? 20 : 23, 0);
        Text name = ai.provider == null ? new TranslatableText(ai.providerName(), AiSettings.providerId())
            : new TranslatableText(ai.providerName());
        addButton(new ButtonWidget(panel.innerX(), panel.contentY, ai.providerWidth, 18,
            new TranslatableText("mcfriend.settings.ai.provider", name), button -> ai.cycle()));
        addButton(new ButtonWidget(ai.toggleX, ai.toggleY, ai.toggleWidth, 18,
            line(ProviderPanel.ENABLED, ai.form.enabled()),
            button -> button.setMessage(line(ProviderPanel.ENABLED, ai.form.toggle()))));

        for (ProviderPanel.Input input : ai.inputs) {
            TextFieldWidget box = new TextFieldWidget(textRenderer, input.x, input.y, input.width, 16,
                new TranslatableText(input.field.label));
            box.setMaxLength(input.field.limit);
            box.setText(ai.value(input.field));
            box.setCursorToStart();
            if (input.field == ProviderPanel.Field.KEY) {
                box.setRenderTextProvider((value, offset) -> new net.minecraft.text.LiteralText(Secrets.mask(value)).asOrderedText());
            }
            box.setEditable(input.editable);
            if (input.editable) box.setChangedListener(value -> ai.edit(input, value));
            addButton(box);
        }
    }

    private void drawAi(MatrixStack matrices) {
        for (ProviderPanel.Input input : ai.inputs) {
            textRenderer.draw(matrices, new TranslatableText(input.field.label), input.labelX, input.labelY, 0xFFE6D7B8);
        }
        String status = ai.status();
        drawWrapped(matrices, new TranslatableText(status), ai.statusY,
            status.contains(".error.") ? 0xFFFF9999 : 0xFFE6D7B8);
    }

    int toggle(int x, int y, int w, String nameKey, String hintKey, BooleanSupplier read, Runnable flip) {
        rememberHint(new ButtonWidget(x, y, w, 20, line(nameKey, read.getAsBoolean()), button -> {
            flip.run();
            button.setMessage(line(nameKey, read.getAsBoolean()));
        }), hintKey);
        return y + panel.row;
    }

    private void rememberHint(ButtonWidget button, String hintKey) {
        hinted.add(button);
        hintText.add(new TranslatableText(hintKey));
        addButton(button);
    }

    void closeToParent() {
        if (this.client != null) this.client.openScreen(parent);
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        this.renderBackground(matrices);
        drawPanel(matrices);
        if (panel.ruleY >= 0) {
            fill(matrices, panel.innerX(), panel.ruleY, panel.innerX() + panel.innerW(), panel.ruleY + 1, 0xFF5A4520);
        }
        drawHeader(matrices);
        super.render(matrices, mouseX, mouseY, delta);
        switch (panel.view) {
            case AI:
                drawAi(matrices);
                break;
            case WELCOME:
                drawWrapped(matrices, new TranslatableText(panel.remote
                    ? "mcfriend.settings.onboarding.welcome.server"
                    : "mcfriend.settings.onboarding.welcome"), panel.contentY, 0xFFE6D7B8);
                break;
            case FINISH:
                drawWrapped(matrices, new TranslatableText("mcfriend.settings.onboarding.done"), panel.contentY, 0xFFE6D7B8);
                break;
            case INTEGRATIONS:
                if (panel.noteY >= 0) {
                    Text note = IntegrationOptions.available().isEmpty()
                        ? new TranslatableText("mcfriend.settings.integration.none")
                        : new TranslatableText("mcfriend.settings.integration.restart");
                    drawWrapped(matrices, note, Math.min(panel.noteY, panel.footerY - 24), 0xFFC8B48A);
                }
                break;
            case HUB:
                if (panel.noteY >= 0) {
                    drawWrapped(matrices, new TranslatableText("mcfriend.settings.server"), panel.noteY, 0xFFC8B48A);
                }
                break;
            case APPEARANCE:
                drawPreview(matrices, mouseX, mouseY);
                break;
            case BEHAVIOR:
            default:
                break;
        }
        for (int i = 0; i < hinted.size(); i++) {
            if (hinted.get(i).isHovered()) {
                this.renderOrderedTooltip(matrices, this.textRenderer.wrapLines(hintText.get(i), 200), mouseX, mouseY);
                break;
            }
        }
    }

    private void drawPanel(MatrixStack matrices) {
        int x1 = panel.panelX;
        int y1 = panel.panelY;
        int x2 = panel.panelX + panel.panelW;
        int y2 = panel.panelY + panel.panelH;
        fill(matrices, x1, y1, x2, y2, 0xF01B1409);
        fill(matrices, x1 + 1, y1 + 1, x2 - 1, y1 + SettingsPanel.HEADER, 0xFF24180C);
        fill(matrices, x1, y1, x2, y1 + 1, 0xFFC9A24A);
        fill(matrices, x1, y2 - 1, x2, y2, 0xFFC9A24A);
        fill(matrices, x1, y1, x1 + 1, y2, 0xFFC9A24A);
        fill(matrices, x2 - 1, y1, x2, y2, 0xFFC9A24A);
        fill(matrices, x1 + 1, y1 + 1, x2 - 1, y1 + 2, 0xFF5A4520);
        fill(matrices, x1 + 1, y2 - 2, x2 - 1, y2 - 1, 0xFF5A4520);
        fill(matrices, x1 + 1, y1 + 1, x1 + 2, y2 - 1, 0xFF5A4520);
        fill(matrices, x2 - 2, y1 + 1, x2 - 1, y2 - 1, 0xFF5A4520);
        fill(matrices, x1 + 2, y1 + SettingsPanel.HEADER, x2 - 2, y1 + SettingsPanel.HEADER + 1, 0xFF5A4520);
    }

    private void drawHeader(MatrixStack matrices) {
        int titleY = panel.panelY + 8;
        if (panel.onboarding) {
            Text step = new TranslatableText("mcfriend.settings.step", panel.stepNumber(), panel.flow.count());
            int stepW = this.textRenderer.getWidth(step);
            this.textRenderer.draw(matrices, step, panel.panelX + panel.panelW - SettingsPanel.PAD - stepW, titleY, 0xFFC8B48A);
        }
        this.textRenderer.draw(matrices, header(), panel.panelX + SettingsPanel.PAD, titleY, 0xFFFFD966);
    }

    private void drawWrapped(MatrixStack matrices, Text text, int y, int color) {
        int shown = y;
        int center = panel.panelX + panel.panelW / 2;
        for (OrderedText line : this.textRenderer.wrapLines(text, Math.max(40, panel.innerW()))) {
            int x = center - this.textRenderer.getWidth(line) / 2;
            this.textRenderer.draw(matrices, line, x, shown, color);
            shown += 11;
        }
    }

    private Text header() {
        return new TranslatableText(SettingsPanel.header(panel.view));
    }

    void addCoatButton(int x, int y, int w) {
        addButton(new ButtonWidget(x, y, w, 20, skinLabel(), button -> {
            panel.cycleSkin();
            button.setMessage(skinLabel());
        }));
    }

    private Text skinLabel() {
        return new TranslatableText("mcfriend.settings.skin", new TranslatableText(BoryaSkin.values()[panel.selectedSkin].translationKey()));
    }

    private static Text speechLabel() {
        return new TranslatableText(SettingsPanel.speechLabel());
    }

    private static Text hearingLine() {
        return new TranslatableText("mcfriend.settings.behavior.hearing", BoryaPreferences.hearingText());
    }

    private static Text line(String nameKey, boolean on) {
        return new TranslatableText("mcfriend.settings.line", new TranslatableText(nameKey), onOff(on));
    }

    private static Text onOff(boolean on) {
        return new TranslatableText(on ? "mcfriend.settings.on" : "mcfriend.settings.off");
    }

    private static Text integrationLine(String id) {
        return new TranslatableText("mcfriend.settings.line", integrationName(id), onOff(IntegrationOptions.enabled(id)));
    }

    private static Text integrationName(String id) {
        return new TranslatableText(SettingsPanel.integrationName(id));
    }

}
