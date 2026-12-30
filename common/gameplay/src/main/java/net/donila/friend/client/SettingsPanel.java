package net.donila.friend.client;

import java.util.List;
import net.donila.friend.client.SettingsFlow.View;
import net.donila.friend.entity.CompanionLooks;
import net.donila.friend.platform.ClientOnly;
import net.donila.friend.settings.BoryaPreferences;
import net.donila.friend.settings.HitReactions;
import net.donila.friend.settings.IntegrationOptions;
import net.donila.friend.settings.Onboarding;

/** Page navigation, widget order and settings actions. Native screens create their own widgets. */
@ClientOnly
final class SettingsPanel {
    static final SettingsFlow.Prompts prompts = new SettingsFlow.Prompts();
    static final int HEADER = 24;
    static final int PAD = 14;
    private final ModSettingsScreen screen;
    final SettingsFlow flow;
    final boolean onboarding;
    final boolean remote;
    View view;
    private int width;
    private int height;
    int selectedSkin;
    AppearanceDraft draft;
    int previewWidth;
    int panelX;
    int panelY;
    int panelW;
    int panelH;
    int contentY;
    int footerY;
    int ruleY;
    int noteY;
    int row;

    SettingsPanel(ModSettingsScreen screen, boolean remote, boolean onboarding, View view) {
        this.screen = screen;
        this.remote = remote;
        this.onboarding = onboarding;
        this.view = view;
        flow = new SettingsFlow(remote);
    }

    static void joined() {
        if (!forgeAcceptance() && !Onboarding.done()) prompts.joined();
    }

    static View pending(boolean ready) {
        if (!ready || !prompts.pending() || forgeAcceptance()) return null;
        return prompts.poll(Onboarding.done(), CompanionProfile.available());
    }

    /** The Forge acceptance client waits for an empty screen while the world loads. */
    private static boolean forgeAcceptance() {
        try {
            Class.forName("net.donila.friend.client.skills.ForgeClientAcceptance");
            return true;
        } catch (ClassNotFoundException ignored) {
            return false;
        }
    }

    void init(int width, int height) {
        this.width = width;
        this.height = height;
        this.noteY = -1;
        this.ruleY = -1;
        row = height < 280 ? 22 : 26;
        if (remote && view != View.HUB && view != View.APPEARANCE && view != View.WELCOME && view != View.FINISH) {
            view = View.HUB;
        }
        switch (view) {
            case HUB: initHub(); break;
            case WELCOME: place(64, true); nav(false, true, false); break;
            case FINISH: place(64, true); nav(true, false, true); break;
            case APPEARANCE: initAppearance(); break;
            case AI: screen.initAi(); nav(true, onboarding, false); break;
            case BEHAVIOR: initBehavior(); break;
            case INTEGRATIONS: initIntegrations(); break;
        }
    }

    void open(View page) {
        if (page != View.APPEARANCE) draft = null;
        view = page;
        screen.rebuildPanel();
    }

    void close() {
        if (view == View.HUB || (onboarding && view == View.WELCOME)) screen.closeToParent();
        else back();
    }

    private void back() {
        open(flow.back(view, onboarding));
    }

    private void next() {
        if (view == View.APPEARANCE) screen.saveCompanion();
        open(flow.next(view));
    }

    private void finish() {
        Onboarding.markDone();
        prompts.finished();
        screen.closeToParent();
    }

    private void nav(boolean back, boolean next, boolean finish) {
        int x = innerX();
        int w = innerW();
        int half = (w - 8) / 2;
        if (back) screen.action(x, footerY, next || finish ? half : w, "mcfriend.settings.back", this::back);
        if (!next && !finish) return;
        int offset = back ? half + 8 : 0;
        if (finish) screen.action(x + offset, footerY, w - offset, "mcfriend.settings.onboarding.finish", this::finish);
        else screen.action(x + offset, footerY, w - offset, "mcfriend.settings.next", this::next);
    }

    private int link(int x, int y, int w, View page) {
        screen.action(x, y, w, header(page), () -> open(page));
        return y + row;
    }

    private void initHub() {
        int body = remote ? row + 26 + 16 + 2 * row : 4 * row + 16 + 2 * row;
        place(body, false);
        int x = innerX();
        int w = innerW();
        int y = contentY;
        y = link(x, y, w, View.APPEARANCE);
        if (remote) {
            noteY = y + 2;
            y += 26;
        } else {
            y = link(x, y, w, View.AI);
            y = link(x, y, w, View.BEHAVIOR);
            y = link(x, y, w, View.INTEGRATIONS);
        }
        ruleY = y + 2;
        y += 16;
        screen.action(x, y, w, "mcfriend.settings.onboarding", screen::openGuide);
        screen.action(x, y + row, w, "gui.done", screen::closeToParent);
    }

    private void initAppearance() {
        if (!CompanionProfile.available()) {
            draft = null;
            place(3 * row, true);
            selectedSkin = CompanionProfile.skin();
            if (CompanionProfile.locallySelectable()) screen.addCoatButton(innerX(), contentY, innerW());
            else screen.readOnly(innerX(), contentY, innerW());
            screen.speechButton(innerX(), contentY + row, innerW());
            screen.action(innerX(), contentY + 2 * row, innerW(), "mcfriend.settings.glow", screen::openGlow);
            nav(true, onboarding, false);
            return;
        }
        prompts.openedAppearance();
        if (draft == null) {
            draft = new AppearanceDraft();
            selectedSkin = CompanionProfile.skin();
        }
        row = Math.max(20, Math.min(row, (height - 76) / 7));
        place(7 * row, true);
        panelW = Math.min(414, width - 16);
        panelX = (width - panelW) / 2;
        previewWidth = innerW() * 36 / 100;
        int x = innerX() + previewWidth + 8;
        int w = innerW() - previewWidth - 8;
        int y = contentY;
        screen.nameField(x, y, w);
        screen.addCoatButton(x, y + row, w);
        screen.appearanceControl(x, y + row * 2, w, AppearanceDraft.Control.EARS);
        screen.appearanceControl(x, y + row * 3, w, AppearanceDraft.Control.SCARF);
        screen.appearanceControl(x, y + row * 4, w, AppearanceDraft.Control.ANIMATION);
        screen.speechButton(x, y + row * 5, w);
        screen.action(x, y + row * 6, w, "mcfriend.settings.glow", screen::openGlow);
        screen.appearanceControl(innerX(), y + row * 5, previewWidth, AppearanceDraft.Control.EXPRESSION);
        screen.appearanceControl(innerX(), y + row * 6, previewWidth, AppearanceDraft.Control.ZOOM);
        int part = (innerW() - 12) / 3;
        screen.action(innerX(), footerY, part, "mcfriend.ears.reset", () -> {
            draft.reset();
            selectedSkin = 0;
            screen.rebuildPanel();
        });
        screen.action(innerX() + part + 6, footerY, part, "gui.cancel", this::back);
        screen.action(innerX() + 2 * (part + 6), footerY, part, "mcfriend.companion.save", () -> {
            if (onboarding) next();
            else {
                screen.saveCompanion();
                back();
            }
        });
    }

    void cycleSkin() {
        selectedSkin = (selectedSkin + 1) % CompanionLooks.SKINS;
        if (draft == null && CompanionProfile.locallySelectable()) screen.cycleLocalSkin();
    }

    int portraitScale() {
        int room = Math.min(row * 5 - 8, previewWidth - 4);
        return (int)(room * (draft.closeUp ? 1.04F : .41F));
    }

    static void cycleSpeech() {
        BubbleHud.Where[] choices = BubbleHud.Where.values();
        BubbleHud.where(choices[(BubbleHud.where().ordinal() + 1) % choices.length]);
    }

    private void initBehavior() {
        place(5 * row, true);
        int x = innerX();
        int w = innerW();
        int y = contentY;
        screen.hearingButton(x, y, w);
        y += row;
        y = screen.toggle(x, y, w, "mcfriend.settings.behavior.explain", "mcfriend.settings.behavior.explain.hint",
            BoryaPreferences::explain, BoryaPreferences::toggleExplain);
        y = screen.toggle(x, y, w, "mcfriend.settings.behavior.paths", "mcfriend.settings.behavior.paths.hint",
            BoryaPreferences::showPaths, BoryaPreferences::togglePaths);
        y = screen.toggle(x, y, w, "mcfriend.settings.behavior.lay", "mcfriend.settings.behavior.lay.hint",
            BoryaPreferences::lay, BoryaPreferences::toggleLay);
        screen.toggle(x, y, w, "mcfriend.settings.behavior.hits", "mcfriend.settings.behavior.hits.hint",
            HitReactions::enabled, HitReactions::toggle);
        nav(true, onboarding, false);
    }

    private void initIntegrations() {
        List<String> ids = IntegrationOptions.available();
        int columns = ids.size() > 1 ? 2 : 1;
        int gridRows = ids.isEmpty() ? 0 : (ids.size() + columns - 1) / columns;
        place(ids.isEmpty() ? 36 : gridRows * row + 28, true);
        int x = innerX();
        int w = innerW();
        int y = contentY;
        if (ids.isEmpty()) {
            noteY = y;
        } else {
            int gap = 8;
            int colW = columns == 2 ? (w - gap) / 2 : w;
            for (int i = 0; i < ids.size(); i++) {
                String id = ids.get(i);
                int col = i % columns;
                int gridRow = i / columns;
                int buttonX = x + col * (colW + gap);
                int buttonW = col == columns - 1 ? w - col * (colW + gap) : colW;
                screen.integrationButton(buttonX, y + gridRow * row, buttonW, id);
            }
            noteY = y + gridRows * row + 4;
        }
        nav(true, onboarding, false);
    }

    void place(int body, boolean footer) {
        int top = HEADER + 6;
        int bottom = footer ? 32 : 10;
        panelW = Math.min(348, this.width - 16);
        if (panelW < 160) panelW = Math.max(120, this.width - 8);
        int wanted = top + body + bottom;
        int limit = Math.max(120, this.height - 16);
        panelH = Math.min(wanted, limit);
        panelX = (this.width - panelW) / 2;
        panelY = Math.max(8, (this.height - panelH) / 2);
        contentY = panelY + top;
        footerY = panelY + panelH - 26;
    }

    int innerX() {
        return panelX + PAD;
    }

    int innerW() {
        return panelW - PAD * 2;
    }

    static String speechLabel() {
        switch (BubbleHud.where()) {
            case CHAT:
                return "mcfriend.settings.speech.chat";
            case ABOVE_HEAD:
                return "mcfriend.settings.speech.head";
            case AND_THERE_AND_THERE:
                return "mcfriend.settings.speech.both";
            case ABOVE_INVENTORY:
            default:
                return "mcfriend.settings.speech.inventory";
        }
    }

    static String header(View view) {
        switch (view) {
            case WELCOME:
                return "mcfriend.settings.onboarding.title";
            case FINISH:
                return "mcfriend.settings.onboarding.ready";
            case APPEARANCE:
                return "mcfriend.settings.group.appearance";
            case AI:
                return "mcfriend.settings.group.ai";
            case BEHAVIOR:
                return "mcfriend.settings.group.behavior";
            case INTEGRATIONS:
                return "mcfriend.settings.group.integrations";
            case HUB:
            default:
                return "mcfriend.settings.title";
        }
    }

    int stepNumber() {
        return flow.step(view);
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
