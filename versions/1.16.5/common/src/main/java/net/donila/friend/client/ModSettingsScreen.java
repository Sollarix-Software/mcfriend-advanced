package net.donila.friend.client;

import java.util.List;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.BoryaPreferences;
import net.donila.friend.settings.HitReactions;
import net.donila.friend.settings.IntegrationOptions;
import net.donila.friend.settings.Onboarding;
import net.donila.friend.settings.PreferredSkin;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;

/**
 * Settings and first-join introduction on 1.16.5.
 * There is no glow screen and no LLM client here, so those pages are omitted.
 */
@ClientOnly
public final class ModSettingsScreen extends Screen {
    private static final int STEPS = 5;
    private static boolean pending;

    private final Screen parent;
    private final boolean onboarding;
    private View view;
    private int noteY = -1;

    public ModSettingsScreen(Screen parent) {
        this(parent, false, View.HUB);
    }

    private ModSettingsScreen(Screen parent, boolean onboarding) {
        this(parent, onboarding, onboarding ? View.WELCOME : View.HUB);
    }

    private ModSettingsScreen(Screen parent, boolean onboarding, View view) {
        super(new TranslatableText("mcfriend.settings.title"));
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

    public static void openIfNeeded(MinecraftClient client) {
        if (!pending || Onboarding.done() || client.player == null || client.currentScreen != null) return;
        pending = false;
        client.openScreen(new ModSettingsScreen(null, true));
    }

    @Override
    public void onClose() {
        if (view != View.HUB && !(onboarding && view == View.WELCOME)) {
            back();
            return;
        }
        if (this.client != null) this.client.openScreen(parent);
    }

    @Override
    protected void init() {
        noteY = -1;
        switch (view) {
            case HUB:
                initHub();
                break;
            case WELCOME:
                nav(false, true, false);
                break;
            case APPEARANCE:
                initAppearance();
                break;
            case BEHAVIOR:
                initBehavior();
                break;
            case INTEGRATIONS:
                initIntegrations();
                break;
            case FINISH:
                nav(true, false, true);
                break;
            default:
                break;
        }
    }

    private void initHub() {
        int left = this.width / 2 - 100;
        int top = this.height / 2 - 72;
        addCoatButton(left, top);
        addButton(new ButtonWidget(left, top + 24, 200, 20, new TranslatableText("mcfriend.settings.group.appearance"),
            button -> open(View.APPEARANCE)));
        addButton(new ButtonWidget(left, top + 48, 200, 20, new TranslatableText("mcfriend.settings.group.behavior"),
            button -> open(View.BEHAVIOR)));
        addButton(new ButtonWidget(left, top + 72, 200, 20, new TranslatableText("mcfriend.settings.group.integrations"),
            button -> open(View.INTEGRATIONS)));
        addButton(new ButtonWidget(left, top + 96, 200, 20, new TranslatableText("mcfriend.settings.onboarding"),
            button -> {
                if (this.client != null) this.client.openScreen(new ModSettingsScreen(this, true));
            }));
        addButton(new ButtonWidget(left, top + 120, 200, 20, new TranslatableText("gui.done"), button -> closeToParent()));
    }

    private void initAppearance() {
        int left = this.width / 2 - 100;
        int y = contentTop();
        addCoatButton(left, y);
        y += 24;
        addButton(new ButtonWidget(left, y, 200, 20, speechLabel(), button -> {
            BubbleHud.Where[] choices = BubbleHud.Where.values();
            BubbleHud.where(choices[(BubbleHud.where().ordinal() + 1) % choices.length]);
            button.setMessage(speechLabel());
        }));
        nav(true, onboarding, false);
    }

    private void initBehavior() {
        int left = this.width / 2 - 100;
        int y = contentTop();
        addButton(new ButtonWidget(left, y, 200, 20, hearingLine(), button -> {
            BoryaPreferences.cycleHearing();
            button.setMessage(hearingLine());
        }));
        y += 24;
        addButton(new ButtonWidget(left, y, 200, 20, line("mcfriend.settings.behavior.explain", BoryaPreferences.explain()), button -> {
            BoryaPreferences.toggleExplain();
            button.setMessage(line("mcfriend.settings.behavior.explain", BoryaPreferences.explain()));
        }));
        y += 24;
        addButton(new ButtonWidget(left, y, 200, 20, line("mcfriend.settings.behavior.paths", BoryaPreferences.showPaths()), button -> {
            BoryaPreferences.togglePaths();
            button.setMessage(line("mcfriend.settings.behavior.paths", BoryaPreferences.showPaths()));
        }));
        y += 24;
        addButton(new ButtonWidget(left, y, 200, 20, line("mcfriend.settings.behavior.lay", BoryaPreferences.lay()), button -> {
            BoryaPreferences.toggleLay();
            button.setMessage(line("mcfriend.settings.behavior.lay", BoryaPreferences.lay()));
        }));
        y += 24;
        addButton(new ButtonWidget(left, y, 200, 20, line("mcfriend.settings.behavior.hits", HitReactions.enabled()), button -> {
            HitReactions.toggle();
            button.setMessage(line("mcfriend.settings.behavior.hits", HitReactions.enabled()));
        }));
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
                addButton(new ButtonWidget(x, rowY, 150, 20, integrationLine(id), button -> {
                    IntegrationOptions.toggle(id);
                    button.setMessage(integrationLine(id));
                }));
                noteY = rowY + 26;
            }
        }
        nav(true, onboarding, false);
    }

    private void nav(boolean back, boolean next, boolean finish) {
        int y = this.height - 28;
        if (back && (next || finish)) {
            addButton(new ButtonWidget(this.width / 2 - 154, y, 150, 20, new TranslatableText("mcfriend.settings.back"), button -> back()));
            if (finish) {
                addButton(new ButtonWidget(this.width / 2 + 4, y, 150, 20, new TranslatableText("mcfriend.settings.onboarding.finish"), button -> {
                    Onboarding.markDone();
                    pending = false;
                    closeToParent();
                }));
            } else {
                addButton(new ButtonWidget(this.width / 2 + 4, y, 150, 20, new TranslatableText("mcfriend.settings.next"), button -> next()));
            }
            return;
        }
        if (next) {
            addButton(new ButtonWidget(this.width / 2 - 100, y, 200, 20, new TranslatableText("mcfriend.settings.next"), button -> next()));
            return;
        }
        if (back) {
            addButton(new ButtonWidget(this.width / 2 - 100, y, 200, 20, new TranslatableText("mcfriend.settings.back"), button -> back()));
        }
    }

    private void open(View nextView) {
        view = nextView;
        if (this.client != null) this.init(this.client, this.width, this.height);
    }

    private void back() {
        if (!onboarding) {
            view = View.HUB;
            if (this.client != null) this.init(this.client, this.width, this.height);
            return;
        }
        switch (view) {
            case APPEARANCE:
                view = View.WELCOME;
                break;
            case BEHAVIOR:
                view = View.APPEARANCE;
                break;
            case INTEGRATIONS:
                view = View.BEHAVIOR;
                break;
            case FINISH:
                view = View.INTEGRATIONS;
                break;
            case WELCOME:
            case HUB:
            default:
                break;
        }
        if (this.client != null) this.init(this.client, this.width, this.height);
    }

    private void next() {
        switch (view) {
            case WELCOME:
                view = View.APPEARANCE;
                break;
            case APPEARANCE:
                view = View.BEHAVIOR;
                break;
            case BEHAVIOR:
                view = View.INTEGRATIONS;
                break;
            case INTEGRATIONS:
                view = View.FINISH;
                break;
            case FINISH:
            case HUB:
            default:
                break;
        }
        if (this.client != null) this.init(this.client, this.width, this.height);
    }

    private void closeToParent() {
        if (this.client != null) this.client.openScreen(parent);
    }

    private int contentTop() {
        return onboarding ? 48 : 40;
    }

    @Override
    public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
        this.renderBackground(matrices);
        super.render(matrices, mouseX, mouseY, delta);
        drawCenteredText(matrices, this.textRenderer, this.title, this.width / 2, 6, 0xFFFFFF);
        if (onboarding) {
            drawCenteredText(matrices, this.textRenderer, new TranslatableText("mcfriend.settings.step", stepNumber(), STEPS),
                this.width / 2, 18, 0xA0A0A0);
        }
        switch (view) {
            case WELCOME:
                drawWrapped(matrices, new TranslatableText("mcfriend.settings.onboarding.welcome"), 40, 0xFFFFFF);
                break;
            case FINISH:
                drawWrapped(matrices, new TranslatableText("mcfriend.settings.onboarding.done"), 40, 0xFFFFFF);
                break;
            case APPEARANCE:
            case BEHAVIOR:
            case INTEGRATIONS:
                drawCenteredText(matrices, this.textRenderer, pageTitle(), this.width / 2, 30, 0xFFFFFF);
                break;
            case HUB:
            default:
                break;
        }
        if (view == View.INTEGRATIONS && noteY >= 0) {
            Text note = IntegrationOptions.available().isEmpty()
                ? new TranslatableText("mcfriend.settings.integration.none")
                : new TranslatableText("mcfriend.settings.integration.restart");
            drawWrapped(matrices, note, Math.min(noteY, this.height - 52), 0xA0A0A0);
        }
    }

    private void drawWrapped(MatrixStack matrices, Text text, int y, int color) {
        int shown = y;
        for (OrderedText line : this.textRenderer.wrapLines(text, this.width - 40)) {
            int x = this.width / 2 - this.textRenderer.getWidth(line) / 2;
            this.textRenderer.draw(matrices, line, x, shown, color);
            shown += 10;
        }
    }

    private Text pageTitle() {
        switch (view) {
            case APPEARANCE:
                return new TranslatableText("mcfriend.settings.group.appearance");
            case BEHAVIOR:
                return new TranslatableText("mcfriend.settings.group.behavior");
            case INTEGRATIONS:
                return new TranslatableText("mcfriend.settings.group.integrations");
            case WELCOME:
                return new TranslatableText("mcfriend.settings.onboarding");
            case FINISH:
                return new TranslatableText("mcfriend.settings.onboarding.finish");
            case HUB:
            default:
                return new TranslatableText("mcfriend.settings.title");
        }
    }

    private int stepNumber() {
        switch (view) {
            case WELCOME:
                return 1;
            case APPEARANCE:
                return 2;
            case BEHAVIOR:
                return 3;
            case INTEGRATIONS:
                return 4;
            case FINISH:
                return 5;
            case HUB:
            default:
                return 1;
        }
    }

    /** Coat cycle. Saves {@code borya.skin} at once. On 1.16.5 this is the same button as {@code BoryaSkin.cycle} (#153). */
    private void addCoatButton(int x, int y) {
        addButton(new ButtonWidget(x, y, 200, 20, skinLabel(), button -> {
            PreferredSkin.set(PreferredSkin.get() + 1);
            PreferredSkin.save();
            button.setMessage(skinLabel());
        }));
    }

    private static Text skinLabel() {
        return new TranslatableText("mcfriend.settings.skin", skinName(PreferredSkin.get()));
    }

    private static Text skinName(int id) {
        switch (id) {
            case 1:
                return new TranslatableText("mcfriend.skin.ginger");
            case 2:
                return new TranslatableText("mcfriend.skin.silver");
            case 3:
                return new TranslatableText("mcfriend.skin.calico");
            case 4:
                return new TranslatableText("mcfriend.skin.siamese");
            case 5:
                return new TranslatableText("mcfriend.skin.tuxedo");
            case 0:
            default:
                return new TranslatableText("mcfriend.skin.black");
        }
    }

    private static Text speechLabel() {
        switch (BubbleHud.where()) {
            case ABOVE_HEAD:
                return new TranslatableText("mcfriend.settings.speech.head");
            case AND_THERE_AND_THERE:
                return new TranslatableText("mcfriend.settings.speech.both");
            case ABOVE_INVENTORY:
            default:
                return new TranslatableText("mcfriend.settings.speech.inventory");
        }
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
        switch (id) {
            case "boats":
                return new TranslatableText("mcfriend.settings.integration.boats");
            case "carryon":
                return new TranslatableText("mcfriend.settings.integration.carryon");
            case "farmersdelight":
                return new TranslatableText("mcfriend.settings.integration.delight");
            case "dynamictrees":
                return new TranslatableText("mcfriend.settings.integration.dynamictrees");
            case "exposure":
                return new TranslatableText("mcfriend.settings.integration.exposure");
            case "handlight":
                return new TranslatableText("mcfriend.settings.integration.handlight");
            case "patpat":
                return new TranslatableText("mcfriend.settings.integration.patpat");
            case "pingwheel":
                return new TranslatableText("mcfriend.settings.integration.pingwheel");
            case "playerrevive":
                return new TranslatableText("mcfriend.settings.integration.playerrevive");
            case "gravestone":
                return new TranslatableText("mcfriend.settings.integration.gravestone");
            case "corpse":
                return new TranslatableText("mcfriend.settings.integration.corpse");
            default:
                return new TranslatableText("mcfriend.settings.integration.none");
        }
    }

    private enum View {
        HUB,
        WELCOME,
        APPEARANCE,
        BEHAVIOR,
        INTEGRATIONS,
        FINISH
    }
}
