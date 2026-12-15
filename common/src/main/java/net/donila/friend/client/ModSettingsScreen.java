package net.donila.friend.client;

import java.util.ArrayList;
import java.util.List;
import net.donila.friend.client.glow.GlowConfigScreen;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.AiProvider;
import net.donila.friend.settings.AiSettings;
import net.donila.friend.settings.BoryaPreferences;
import net.donila.friend.settings.HitReactions;
import net.donila.friend.settings.IntegrationOptions;
import net.donila.friend.settings.Onboarding;
import net.donila.friend.settings.PreferredSkin;
import net.donila.friend.settings.Secrets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

@ClientOnly
public final class ModSettingsScreen extends Screen {
    private static final int STEPS = 6;
    private static boolean pending;

    private final Screen parent;
    private final boolean onboarding;
    private View view;
    private final List<Caption> captions = new ArrayList<>();
    private EditBox modelBox;
    private EditBox urlBox;
    private EditBox keyBox;
    private EditBox temperatureBox;
    private EditBox tokensBox;
    private EditBox timeoutBox;
    private int statusY;
    private int noteY = -1;
    private String statusKey = "mcfriend.settings.ai.ok";

    public ModSettingsScreen(Screen parent) {
        this(parent, false, View.HUB);
    }

    private ModSettingsScreen(Screen parent, boolean onboarding) {
        this(parent, onboarding, onboarding ? View.WELCOME : View.HUB);
    }

    private ModSettingsScreen(Screen parent, boolean onboarding, View view) {
        super(Component.translatable("mcfriend.settings.title"));
        this.parent = parent;
        this.onboarding = onboarding;
        this.view = view;
    }

    public static void joined() {
        if (forgeAcceptance() || Onboarding.done()) return;
        pending = true;
    }

    /** The Forge 1.20.1 acceptance client waits for an empty screen while the world loads. */
    private static boolean forgeAcceptance() {
        try {
            Class.forName("net.donila.friend.client.skills.ForgeClientAcceptance");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    public static void openIfNeeded(Minecraft client) {
        if (!pending || Onboarding.done() || client.player == null || client.screen != null) return;
        pending = false;
        client.setScreen(new ModSettingsScreen(null, true));
    }

    @Override
    public void onClose() {
        if (view != View.HUB && !(onboarding && view == View.WELCOME)) {
            back();
            return;
        }
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }

    @Override
    protected void init() {
        captions.clear();
        modelBox = null;
        urlBox = null;
        keyBox = null;
        temperatureBox = null;
        tokensBox = null;
        timeoutBox = null;
        noteY = -1;
        switch (view) {
            case HUB -> initHub();
            case WELCOME -> initWelcome();
            case APPEARANCE -> initAppearance();
            case AI -> initAi();
            case BEHAVIOR -> initBehavior();
            case INTEGRATIONS -> initIntegrations();
            case FINISH -> initFinish();
        }
    }

    private void initHub() {
        int left = this.width / 2 - 100;
        int top = this.height / 2 - 84;
        addCoatButton(left, top);
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.group.appearance"),
            button -> open(View.APPEARANCE)).bounds(left, top + 24, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.group.ai"),
            button -> open(View.AI)).bounds(left, top + 48, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.group.behavior"),
            button -> open(View.BEHAVIOR)).bounds(left, top + 72, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.group.integrations"),
            button -> open(View.INTEGRATIONS)).bounds(left, top + 96, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.onboarding"),
            button -> {
                if (this.minecraft != null) this.minecraft.setScreen(new ModSettingsScreen(this, true));
            }).bounds(left, top + 120, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> closeToParent())
            .bounds(left, top + 144, 200, 20).build());
    }

    private void initWelcome() {
        nav(false, true, false);
    }

    private void initFinish() {
        nav(true, false, true);
    }

    private void initAppearance() {
        int left = this.width / 2 - 100;
        int y = contentTop();
        addCoatButton(left, y);
        y += 24;
        addRenderableWidget(Button.builder(speechLabel(), button -> {
            BubbleHud.Where[] choices = BubbleHud.Where.values();
            BubbleHud.where(choices[(BubbleHud.where().ordinal() + 1) % choices.length]);
            button.setMessage(speechLabel());
        }).bounds(left, y, 200, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.glow"),
            button -> {
                if (this.minecraft != null) this.minecraft.setScreen(new GlowConfigScreen(this));
            }).bounds(left, y, 200, 20).build());
        nav(true, onboarding, false);
    }

    private void initBehavior() {
        int left = this.width / 2 - 100;
        int y = contentTop();
        addRenderableWidget(Button.builder(hearingLine(), button -> {
            BoryaPreferences.cycleHearing();
            button.setMessage(hearingLine());
        }).bounds(left, y, 200, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(line("mcfriend.settings.behavior.explain", BoryaPreferences.explain()), button -> {
            BoryaPreferences.toggleExplain();
            button.setMessage(line("mcfriend.settings.behavior.explain", BoryaPreferences.explain()));
        }).bounds(left, y, 200, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(line("mcfriend.settings.behavior.paths", BoryaPreferences.showPaths()), button -> {
            BoryaPreferences.togglePaths();
            button.setMessage(line("mcfriend.settings.behavior.paths", BoryaPreferences.showPaths()));
        }).bounds(left, y, 200, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(line("mcfriend.settings.behavior.lay", BoryaPreferences.lay()), button -> {
            BoryaPreferences.toggleLay();
            button.setMessage(line("mcfriend.settings.behavior.lay", BoryaPreferences.lay()));
        }).bounds(left, y, 200, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(line("mcfriend.settings.behavior.hits", HitReactions.enabled()), button -> {
            HitReactions.toggle();
            button.setMessage(line("mcfriend.settings.behavior.hits", HitReactions.enabled()));
        }).bounds(left, y, 200, 20).build());
        nav(true, onboarding, false);
    }

    private void initIntegrations() {
        List<String> ids = IntegrationOptions.available();
        int y = contentTop();
        if (ids.isEmpty()) {
            noteY = y;
        } else {
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                int col = i % 2;
                int row = i / 2;
                int x = this.width / 2 - 154 + col * 158;
                int rowY = y + row * 24;
                addRenderableWidget(Button.builder(integrationLine(id), button -> {
                    IntegrationOptions.toggle(id);
                    button.setMessage(integrationLine(id));
                }).bounds(x, rowY, 150, 20).build());
                noteY = rowY + 26;
            }
        }
        nav(true, onboarding, false);
    }

    private void initAi() {
        int left = this.width / 2 - 100;
        int labelX = Math.max(4, this.width / 2 - 155);
        int boxX = labelX + 86;
        int boxW = Math.min(190, this.width - boxX - 4);
        int y = contentTop();
        addRenderableWidget(Button.builder(providerLine(), button -> {
            AiSettings.cycle();
            rebuildWidgets();
        }).bounds(left, y, 200, 20).build());
        y += 24;
        addRenderableWidget(Button.builder(line("mcfriend.settings.ai.enabled", AiSettings.enabled()), button -> {
            AiSettings.toggleEnabled();
            button.setMessage(line("mcfriend.settings.ai.enabled", AiSettings.enabled()));
            refreshStatus();
        }).bounds(left, y, 200, 20).build());
        y += 24;
        modelBox = sideBox(labelX, boxX, y, boxW, "mcfriend.settings.ai.model", AiSettings.model(), 128);
        modelBox.setResponder(value -> {
            AiSettings.tryModel(value);
            refreshStatus();
        });
        y += 22;
        AiProvider shown = AiSettings.displayed();
        if (shown != null && shown.editsUrl()) {
            urlBox = sideBox(labelX, boxX, y, boxW, "mcfriend.settings.ai.url", AiSettings.url(), 512);
            urlBox.setResponder(value -> {
                AiSettings.tryUrl(value);
                refreshStatus();
            });
            y += 22;
        } else if (shown != null && shown.fixedUrl() != null) {
            captions.add(new Caption(labelX, y + 6, Component.translatable("mcfriend.settings.line",
                Component.translatable("mcfriend.settings.ai.url"), Component.literal(shown.fixedUrl()))));
            y += 18;
        }
        if (shown != null && shown.usesKey()) {
            captions.add(new Caption(labelX, y + 6, Component.translatable("mcfriend.settings.ai.key")));
            keyBox = new SecretBox(this.font, boxX, y, boxW, 20);
            keyBox.setValue(AiSettings.apiKey());
            keyBox.setResponder(value -> {
                AiSettings.setApiKey(value);
                refreshStatus();
            });
            addRenderableWidget(keyBox);
            y += 22;
        }
        y += 12;
        int column = Math.max(4, this.width / 2 - 154);
        int numberW = Math.min(96, (this.width - column - 8) / 3);
        temperatureBox = aboveBox(column, y, numberW, "mcfriend.settings.ai.temperature", AiSettings.temperatureText());
        tokensBox = aboveBox(column + numberW + 4, y, numberW, "mcfriend.settings.ai.tokens", AiSettings.tokensText());
        timeoutBox = aboveBox(column + (numberW + 4) * 2, y, numberW, "mcfriend.settings.ai.timeout", AiSettings.timeoutText());
        temperatureBox.setResponder(value -> {
            AiSettings.tryTemperature(value);
            refreshStatus();
        });
        tokensBox.setResponder(value -> {
            AiSettings.tryTokens(value);
            refreshStatus();
        });
        timeoutBox.setResponder(value -> {
            AiSettings.tryTimeout(value);
            refreshStatus();
        });
        statusY = y + 24;
        refreshStatus();
        nav(true, onboarding, false);
    }

    private EditBox sideBox(int labelX, int boxX, int y, int width, String labelKey, String value, int max) {
        captions.add(new Caption(labelX, y + 6, Component.translatable(labelKey)));
        return input(boxX, y, width, labelKey, value, max);
    }

    private EditBox aboveBox(int x, int y, int width, String labelKey, String value) {
        captions.add(new Caption(x, y - 10, Component.translatable(labelKey)));
        return input(x, y, width, labelKey, value, 8);
    }

    private EditBox input(int x, int y, int width, String labelKey, String value, int max) {
        EditBox field = new EditBox(this.font, x, y, width, 20, Component.translatable(labelKey));
        field.setMaxLength(max);
        field.setValue(value);
        addRenderableWidget(field);
        return field;
    }

    private void nav(boolean back, boolean next, boolean finish) {
        int y = this.height - 28;
        if (back && (next || finish)) {
            addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.back"), button -> back())
                .bounds(this.width / 2 - 154, y, 150, 20).build());
            if (finish) {
                addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.onboarding.finish"), button -> {
                    Onboarding.markDone();
                    pending = false;
                    closeToParent();
                }).bounds(this.width / 2 + 4, y, 150, 20).build());
            } else {
                addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.next"), button -> next())
                    .bounds(this.width / 2 + 4, y, 150, 20).build());
            }
            return;
        }
        if (next) {
            addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.next"), button -> next())
                .bounds(this.width / 2 - 100, y, 200, 20).build());
            return;
        }
        if (back) {
            addRenderableWidget(Button.builder(Component.translatable("mcfriend.settings.back"), button -> back())
                .bounds(this.width / 2 - 100, y, 200, 20).build());
        }
    }

    private void open(View next) {
        view = next;
        rebuildWidgets();
    }

    private void back() {
        if (!onboarding) {
            view = View.HUB;
            rebuildWidgets();
            return;
        }
        view = switch (view) {
            case APPEARANCE -> View.WELCOME;
            case AI -> View.APPEARANCE;
            case BEHAVIOR -> View.AI;
            case INTEGRATIONS -> View.BEHAVIOR;
            case FINISH -> View.INTEGRATIONS;
            case WELCOME, HUB -> view;
        };
        rebuildWidgets();
    }

    private void next() {
        view = switch (view) {
            case WELCOME -> View.APPEARANCE;
            case APPEARANCE -> View.AI;
            case AI -> View.BEHAVIOR;
            case BEHAVIOR -> View.INTEGRATIONS;
            case INTEGRATIONS -> View.FINISH;
            case FINISH, HUB -> view;
        };
        rebuildWidgets();
    }

    private void closeToParent() {
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }

    private int contentTop() {
        return onboarding ? 48 : 40;
    }

    private void refreshStatus() {
        statusKey = AiSettings.status(
            urlBox != null ? urlBox.getValue() : AiSettings.url(),
            modelBox != null ? modelBox.getValue() : AiSettings.model(),
            keyBox != null ? keyBox.getValue() : AiSettings.apiKey(),
            temperatureBox != null ? temperatureBox.getValue() : AiSettings.temperatureText(),
            tokensBox != null ? tokensBox.getValue() : AiSettings.tokensText(),
            timeoutBox != null ? timeoutBox.getValue() : AiSettings.timeoutText());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        this.renderBackground(graphics, mouseX, mouseY, delta);
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 6, 0xFFFFFF);
        if (onboarding) {
            graphics.drawCenteredString(this.font, Component.translatable("mcfriend.settings.step", stepNumber(), STEPS),
                this.width / 2, 18, 0xA0A0A0);
        }
        switch (view) {
            case HUB -> {
            }
            case WELCOME -> drawWrapped(graphics, Component.translatable("mcfriend.settings.onboarding.welcome"), 40, 0xFFFFFF);
            case FINISH -> drawWrapped(graphics, Component.translatable("mcfriend.settings.onboarding.done"), 40, 0xFFFFFF);
            case APPEARANCE, AI, BEHAVIOR, INTEGRATIONS -> graphics.drawCenteredString(this.font, pageTitle(), this.width / 2, 30, 0xFFFFFF);
        }
        for (Caption caption : captions) {
            graphics.drawString(this.font, caption.text, caption.x, caption.y, 0xA0A0A0);
        }
        if (view == View.AI) {
            graphics.drawCenteredString(this.font, statusText(statusKey), this.width / 2, statusY, statusColor(statusKey));
        }
        if (view == View.INTEGRATIONS && noteY >= 0) {
            Component note = IntegrationOptions.available().isEmpty()
                ? Component.translatable("mcfriend.settings.integration.none")
                : Component.translatable("mcfriend.settings.integration.restart");
            drawWrapped(graphics, note, Math.min(noteY, this.height - 52), 0xA0A0A0);
        }
    }

    private int drawWrapped(GuiGraphics graphics, Component text, int y, int color) {
        int shown = y;
        for (FormattedCharSequence line : this.font.split(text, this.width - 40)) {
            graphics.drawCenteredString(this.font, line, this.width / 2, shown, color);
            shown += 10;
        }
        return shown;
    }

    private Component pageTitle() {
        return switch (view) {
            case APPEARANCE -> Component.translatable("mcfriend.settings.group.appearance");
            case AI -> Component.translatable("mcfriend.settings.group.ai");
            case BEHAVIOR -> Component.translatable("mcfriend.settings.group.behavior");
            case INTEGRATIONS -> Component.translatable("mcfriend.settings.group.integrations");
            case HUB -> Component.translatable("mcfriend.settings.title");
            case WELCOME -> Component.translatable("mcfriend.settings.onboarding");
            case FINISH -> Component.translatable("mcfriend.settings.onboarding.finish");
        };
    }

    private int stepNumber() {
        return switch (view) {
            case WELCOME -> 1;
            case APPEARANCE -> 2;
            case AI -> 3;
            case BEHAVIOR -> 4;
            case INTEGRATIONS -> 5;
            case FINISH -> 6;
            case HUB -> 1;
        };
    }

    /** Coat cycle. Saves {@code borya.skin} at once. Replace {@code PreferredSkin} with {@code BoryaSkins} (#154). */
    private void addCoatButton(int x, int y) {
        addRenderableWidget(Button.builder(skinLabel(), button -> {
            PreferredSkin.set(PreferredSkin.get() + 1);
            PreferredSkin.save();
            button.setMessage(skinLabel());
        }).bounds(x, y, 200, 20).build());
    }

    private static Component skinLabel() {
        return Component.translatable("mcfriend.settings.skin", skinName(PreferredSkin.get()));
    }

    private static Component skinName(int id) {
        return switch (id) {
            case 0 -> Component.translatable("mcfriend.skin.black");
            case 1 -> Component.translatable("mcfriend.skin.ginger");
            case 2 -> Component.translatable("mcfriend.skin.silver");
            case 3 -> Component.translatable("mcfriend.skin.calico");
            case 4 -> Component.translatable("mcfriend.skin.siamese");
            case 5 -> Component.translatable("mcfriend.skin.tuxedo");
            default -> Component.translatable("mcfriend.skin.black");
        };
    }

    private static Component speechLabel() {
        String key = switch (BubbleHud.where()) {
            case ABOVE_HEAD -> "mcfriend.settings.speech.head";
            case ABOVE_INVENTORY -> "mcfriend.settings.speech.inventory";
            case AND_THERE_AND_THERE -> "mcfriend.settings.speech.both";
        };
        return Component.translatable(key);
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

    private static Component providerLine() {
        AiProvider provider = AiSettings.displayed();
        Component name = provider == null
            ? Component.translatable("mcfriend.settings.ai.provider.unknown", AiSettings.providerId())
            : providerName(provider);
        return Component.translatable("mcfriend.settings.ai.provider", name);
    }

    private static Component providerName(AiProvider provider) {
        return switch (provider) {
            case OLLAMA -> Component.translatable("mcfriend.settings.ai.provider.ollama");
            case OPENAI -> Component.translatable("mcfriend.settings.ai.provider.openai");
            case OPENROUTER -> Component.translatable("mcfriend.settings.ai.provider.openrouter");
            case LMSTUDIO -> Component.translatable("mcfriend.settings.ai.provider.lmstudio");
            case COMPATIBLE -> Component.translatable("mcfriend.settings.ai.provider.compatible");
        };
    }

    private static Component integrationLine(String id) {
        return Component.translatable("mcfriend.settings.line", integrationName(id), onOff(IntegrationOptions.enabled(id)));
    }

    private static Component integrationName(String id) {
        return switch (id) {
            case "boats" -> Component.translatable("mcfriend.settings.integration.boats");
            case "carryon" -> Component.translatable("mcfriend.settings.integration.carryon");
            case "farmersdelight" -> Component.translatable("mcfriend.settings.integration.delight");
            case "dynamictrees" -> Component.translatable("mcfriend.settings.integration.dynamictrees");
            case "exposure" -> Component.translatable("mcfriend.settings.integration.exposure");
            case "handlight" -> Component.translatable("mcfriend.settings.integration.handlight");
            case "patpat" -> Component.translatable("mcfriend.settings.integration.patpat");
            case "pingwheel" -> Component.translatable("mcfriend.settings.integration.pingwheel");
            case "playerrevive" -> Component.translatable("mcfriend.settings.integration.playerrevive");
            case "gravestone" -> Component.translatable("mcfriend.settings.integration.gravestone");
            case "corpse" -> Component.translatable("mcfriend.settings.integration.corpse");
            default -> Component.translatable("mcfriend.settings.integration.none");
        };
    }

    private static Component statusText(String key) {
        return switch (key) {
            case "mcfriend.settings.ai.ok" -> Component.translatable("mcfriend.settings.ai.ok");
            case "mcfriend.settings.ai.off" -> Component.translatable("mcfriend.settings.ai.off");
            case "mcfriend.settings.ai.error.provider" -> Component.translatable("mcfriend.settings.ai.error.provider");
            case "mcfriend.settings.ai.error.url" -> Component.translatable("mcfriend.settings.ai.error.url");
            case "mcfriend.settings.ai.error.model" -> Component.translatable("mcfriend.settings.ai.error.model");
            case "mcfriend.settings.ai.error.key" -> Component.translatable("mcfriend.settings.ai.error.key");
            case "mcfriend.settings.ai.error.temperature" -> Component.translatable("mcfriend.settings.ai.error.temperature");
            case "mcfriend.settings.ai.error.tokens" -> Component.translatable("mcfriend.settings.ai.error.tokens");
            case "mcfriend.settings.ai.error.timeout" -> Component.translatable("mcfriend.settings.ai.error.timeout");
            default -> Component.translatable("mcfriend.settings.ai.error.provider");
        };
    }

    private static int statusColor(String key) {
        if ("mcfriend.settings.ai.ok".equals(key)) return 0x55FF55;
        if ("mcfriend.settings.ai.off".equals(key)) return 0xFFCC55;
        return 0xFF5555;
    }

    private enum View {
        HUB,
        WELCOME,
        APPEARANCE,
        AI,
        BEHAVIOR,
        INTEGRATIONS,
        FINISH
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
