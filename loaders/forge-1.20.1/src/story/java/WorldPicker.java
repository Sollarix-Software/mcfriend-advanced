package net.donila.friend.storykit;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

import net.donila.friend.client.StoryArt;
import net.donila.friend.forge.hub.HubAccount;
import net.donila.friend.story.StoryHost;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Owned by the selected kit. Ordinary saves and their controls stay entirely vanilla. */
@Mod.EventBusSubscriber(modid = "mcfriend_storykit", value = Dist.CLIENT)
public final class WorldPicker extends Screen {
    private final SelectWorldScreen worlds;
    private final boolean online;
    private final List<StoryCatalog.Card> cards = new ArrayList<>();
    private StoryImages images = new StoryImages();
    private HubAccount owner;
    private long searchAt;
    private String language;
    private String gate;
    private String refusal;
    private boolean loaded;
    private String cursor;
    private String query = "";
    private int generation;
    private boolean busy;
    private boolean failed;
    private EditBox search;
    private Rows rows;
    private Button details, more, refresh, submit, link;

    @SubscribeEvent
    public static void attach(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof SelectWorldScreen screen)) return;
        StoryHost.active().ifPresent(kit -> event.addListener(mode(screen.width,
                Component.translatable(kit.menu().worldsKey()), text("installed"),
                () -> Minecraft.getInstance().setScreen(new WorldPicker(screen, false)))));
    }

    private static Button mode(int width, Component current, Component next, Runnable change) {
        boolean narrow = width < 456;
        int w = Math.min(120, width / 2 - 60);
        return Button.builder(current.copy().append("  ›"), button -> change.run())
                .bounds(6, narrow ? 3 : 12, w, narrow ? 17 : 20)
                .tooltip(Tooltip.create(text("next", next))).build();
    }

    static Component text(String key, Object... args) {
        return Component.translatable("mcfriend_kit." + key, args);
    }

    private WorldPicker(SelectWorldScreen worlds, boolean online) {
        super(text(online ? "workshop" : "installed"));
        this.worlds = worlds;
        this.online = online;
    }

    @Override protected void init() {
        int x = width / 2;
        boolean narrow = width < 456;
        if (!online) {
            HubAccount current = HubAccount.current();
            if (owner == null || !owner.sameInstallation() || current == null || !current.canReadLibrary()) {
                if (owner != null && images != null) {
                    images.close();
                    images = null;
                }
                clearLibrary();
                search = null;
                query = "";
            }
            owner = current;
            gate = owner == null ? "account_required" : owner.canReadLibrary() ? null : "scope_required";
        }
        // ObjectSelectionList also paints the areas above and below its viewport.
        // Draw it before every control, including the header and search field.
        if (images == null) images = new StoryImages();
        details = link = null;
        rows = addRenderableWidget(new Rows());
        addRenderableWidget(mode(width, title, text(online ? "worlds" : "workshop"),
                () -> minecraft.setScreen(online ? worlds : new WorldPicker(worlds, true))));
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(x + 2, height - 28, 148, 20).build());
        if (!online && HubAccount.canLink()) {
            link = addRenderableWidget(Button.builder(text("link"), b -> HubAccount.link(this))
                    .bounds(x - 150, height - 28, 148, 20).build());
            link.visible = gate != null;
        }
        if (gate != null) return;
        if (online) {
            int w = Math.min(116, x - 60);
            addRenderableWidget(Button.builder(text("create"), b -> createMap())
                    .bounds(width - 6 - w, narrow ? 3 : 12, w, narrow ? 17 : 20).build());
        }
        String input = search == null ? query : search.getValue();
        search = addRenderableWidget(new EditBox(font, x - 100, 22, 200, 20, text("search")));
        search.setMaxLength(256);
        search.setFilter(value -> value.codePointCount(0, value.length()) <= 128);
        search.setHint(text("hint"));
        search.setValue(input);
        submit = addRenderableWidget(Button.builder(text(online ? "search" : "play"), b -> {
            if (online) reload(false);
            else if (canPlay()) authorize(this::showPlay);
        }).bounds(x - 150, height - 52, 98, 20).build());
        more = addRenderableWidget(Button.builder(text("more"), b -> reload(true))
                .bounds(x - 49, height - 52, 98, 20).build());
        refresh = addRenderableWidget(Button.builder(text("refresh"), b -> reload(false))
                .bounds(x + 52, height - 52, 98, 20).build());
        details = addRenderableWidget(Button.builder(text("details"), b -> showSelected())
                .bounds(x - 150, height - 28, 148, 20).build());
        search.setResponder(this::scheduleSearch);
        setInitialFocus(search);
        rows.update();
        if (language != null && !language.equals(minecraft.getLanguageManager().getSelected())) {
            generation++;
            busy = loaded = false;
        }
        if (!loaded && !busy && searchAt == 0) reload(false);
        buttons();
    }

    private boolean changed() {
        if (online) return false;
        if (owner == null) return HubAccount.current() != null;
        return !owner.active() || owner.canReadLibrary() != (gate == null);
    }

    @Override public void tick() {
        if (changed()) rebuildWidgets();
        if (search != null) {
            search.tick();
            if (searchAt != 0 && Util.getMillis() >= searchAt) reload(false);
        }
    }

    private void scheduleSearch(String value) {
        if (loaded && !busy && value.strip().equals(query)) return;
        // Invalidate the previous request immediately, before the next request is due.
        generation++;
        busy = loaded = failed = false;
        cursor = null;
        cards.clear();
        searchAt = Util.getMillis() + 350;
        rows.update();
        buttons();
    }

    private void clearLibrary() {
        searchAt = 0;
        refusal = null;
        generation++;
        busy = loaded = failed = false;
        cursor = null;
        cards.clear();
        if (rows != null) rows.update();
    }

    @Override public void removed() {
        searchAt = 0;
        if (images != null) images.close();
        images = null;
        if (!online) clearLibrary();
        else {
            generation++;
            busy = false;
        }
    }

    private boolean canPlay() {
        Row selected = rows.getSelected();
        return !online && !busy && !changed() && selected != null && selected.card.available();
    }

    private void buttons() {
        refresh.active = !busy;
        submit.active = online ? !busy : canPlay();
        more.active = !busy && cursor != null && search.getValue().strip().equals(query);
        details.active = !busy && rows.getSelected() != null;
        details.visible = refusal == null;
        if (link != null) link.visible = refusal != null;
    }

    private void reload(boolean append) {
        if (busy || gate != null || changed()) return;
        searchAt = 0;
        refusal = null;
        if (!append) {
            query = search.getValue().strip();
            cursor = null;
            cards.clear();
            loaded = false;
            rows.update();
        }
        String page = cursor;
        String term = query;
        String locale = minecraft.getLanguageManager().getSelected();
        language = locale;
        int request = ++generation;
        busy = true;
        failed = false;
        buttons();
        CompletableFuture<StoryCatalog.Page> fetch = online
                ? CompletableFuture.supplyAsync(() -> parse(() -> StoryCatalog.workshop(locale, term, page)))
                : owner.library(term.isEmpty() ? null : term, page, locale)
                        .thenApplyAsync(json -> parse(() -> StoryCatalog.library(json, page)));
        fetch.whenCompleteAsync((result, error) -> {
            if (request != generation || minecraft.screen != this || changed()) return;
            busy = false;
            failed = error != null;
            if (!failed) {
                double scroll = append ? rows.getScrollAmount() : 0;
                cards.addAll(result.items());
                cursor = result.nextCursor();
                loaded = true;
                rows.update();
                rows.setScrollAmount(scroll);
            } else if (!online) {
                int status = status(error);
                if (status == 401 || status == 403) {
                    refusal = status == 401 ? "account_required" : "scope_required";
                    failed = false;
                }
                cards.clear();
                cursor = null;
                rows.update();
            }
            buttons();
        }, minecraft);
    }

    @FunctionalInterface
    private interface Read<T> { T get() throws IOException; }

    private static <T> T parse(Read<T> read) {
        try {
            return read.get();
        } catch (IOException invalid) {
            throw new CompletionException(invalid);
        }
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (gate == null && (key == 257 || key == 335)) {
            if (search.isFocused()) { reload(false); return true; }
            if (getFocused() == rows) { showSelected(); return true; }
        }
        return super.keyPressed(key, scan, mods);
    }

    private static Component heading(StoryCatalog.Card card) {
        return card.available() ? Component.literal(card.title()) : text("unavailable");
    }

    private void showSelected() {
        Row selected = rows.getSelected();
        if (selected == null || busy || changed()) return;
        var card = selected.card;
        Component body = card.available() ? Component.literal(card.author() + " · " + card.version()
                + "\n\n" + card.summary()) : text("unavailable_hint", card.storyId());
        if (online) {
            HubAccount account = HubAccount.current();
            minecraft.setScreen(KitInfo.card(this, heading(card), body, card, () -> true,
                    new KitInfo.Choice(text("add"), view -> add(view, account, card))));
            return;
        }
        HubAccount account = owner;
        var remove = new KitInfo.Choice(text("remove"), view -> confirmRemoval(account, card));
        var play = new KitInfo.Choice(text("play"), view -> play(view, account));
        minecraft.setScreen(KitInfo.card(this, heading(card), body, card, account::canReadLibrary,
                card.available() ? new KitInfo.Choice[]{play, remove} : new KitInfo.Choice[]{remove}));
    }

    private boolean writable(HubAccount account) {
        if (account == null || !account.active()) {
            requireAccount();
            return false;
        }
        if (!account.canWriteLibrary()) {
            requireScope();
            return false;
        }
        return true;
    }

    private void add(KitInfo view, HubAccount account, StoryCatalog.Card card) {
        if (!writable(account)) return;
        var request = account.addToLibrary(card.storyId())
                .thenApplyAsync(json -> parse(() -> StoryCatalog.added(json, card.storyId())));
        view.waitFor(request, (added, error) -> {
            if (error != null) libraryError(error);
            else if (!account.active()) requireAccount();
            else minecraft.setScreen(KitInfo.details(this, text("added"), heading(added), account::active));
        });
    }

    private void confirmRemoval(HubAccount account, StoryCatalog.Card card) {
        if (!writable(account)) return;
        String label = card.available() ? card.title() : card.storyId();
        minecraft.setScreen(KitInfo.details(this, text("remove"), text("confirm_hint", label),
                account::canReadLibrary, new KitInfo.Choice(text("confirm_remove"), view -> {
                    if (!writable(account)) return;
                    view.waitFor(account.removeFromLibrary(card.storyId()), (result, error) -> {
                        if (error != null) libraryError(error);
                        else {
                            search = null;
                            query = "";
                            minecraft.setScreen(this);
                        }
                    });
                })));
    }

    private void play(KitInfo view, HubAccount account) {
        view.waitFor(account.verifyLibrary(), (valid, error) -> {
            if (error != null) accessFailed();
            else if (!Boolean.TRUE.equals(valid)) requireAccount();
            else showPlay(account);
        });
    }

    private void showPlay(HubAccount account) {
        minecraft.setScreen(KitInfo.details(this, text("play"), text("not_playable"), account::canReadLibrary));
    }

    private static int status(Throwable error) {
        while (error instanceof CompletionException && error.getCause() != null) error = error.getCause();
        return error instanceof HubAccount.LibraryFailure failure ? failure.status() : 0;
    }

    private void libraryError(Throwable error) {
        int status = status(error);
        if (status == 401) requireAccount();
        else if (status == 403) requireScope();
        else minecraft.setScreen(new KitInfo(this, text(status == 404 ? "unavailable" : "library_failed"),
                text(status == 404 ? "gone" : "library_retry"), null, null));
    }

    private void createMap() {
        if (StoryHost.active().orElseThrow().descriptor().kind() == StoryHost.Kind.DEVKIT) {
            authorize(account -> Creation.open(this, account));
        } else {
            Creation.open(this, null);
        }
    }

    private void authorize(Consumer<HubAccount> action) {
        if (busy || changed()) return;
        HubAccount account = online ? HubAccount.current() : owner;
        if (account == null) { requireAccount(); return; }
        int request = ++generation;
        busy = true;
        buttons();
        var proof = online ? account.verify() : account.verifyLibrary();
        proof.whenCompleteAsync((valid, error) -> {
            if (generation != request || minecraft.screen != this) return;
            busy = false;
            buttons();
            if (error != null) accessFailed();
            else if (Boolean.TRUE.equals(valid) && account.active()) action.accept(account);
            else requireAccount();
        }, minecraft);
    }

    private void accessFailed() {
        minecraft.setScreen(new KitInfo(this, text("access_failed"), text("project.retry_access"), null, null));
    }

    private void requireAccount() {
        minecraft.setScreen(new KitInfo(this, text("account_required"), text("account_hint"),
                HubAccount.canLink() ? text("link") : null, () -> HubAccount.link(this)));
    }

    private void requireScope() {
        minecraft.setScreen(new KitInfo(this, text("scope_required"), text("scope_hint"),
                HubAccount.canLink() ? text("link") : null, () -> HubAccount.link(this)));
    }

    @Override public void onClose() { minecraft.setScreen(worlds); }

    @Override public Component getNarrationMessage() {
        var message = title.copy();
        if (changed()) return message;
        String blocked = gate != null ? gate : refusal;
        if (blocked != null) return message.append(". ").append(text(blocked)).append(". ").append(hint(blocked));
        if (emptyLibrary()) return message.append(". ").append(text("empty_library")).append(". ")
                .append(hint("empty_library"));
        if (failed || busy || (rows != null && rows.children().isEmpty())) {
            message.append(". ").append(text(failed ? "failed" : busy || searchAt != 0 ? "loading" : online ? "empty_online" : "empty_library"));
        }
        if (rows != null) for (Row row : rows.children()) message.append(". ").append(row.getNarration());
        return message;
    }

    private boolean emptyLibrary() {
        return !online && !failed && !busy && searchAt == 0 && loaded && cards.isEmpty();
    }

    private Component hint(String state) {
        return switch (state) {
            case "account_required" -> text("library_hint");
            case "scope_required" -> text("scope_hint");
            default -> text(query.isEmpty() ? "empty_hint" : "filter_hint");
        };
    }

    private void drawHint(GuiGraphics graphics, String state) {
        int layout = Math.min(544, width - 28);
        int panelWidth = Math.min(248, Math.max(160, (layout - 16) / 2));
        int left = (width - layout) / 2;
        int top = 72, bottom = height - 63;
        int center = (top + bottom) / 2;
        int textLeft = left + panelWidth + 16;
        int column = layout - panelWidth - 16;
        int art = Math.min(panelWidth, 2 * (bottom - top));
        graphics.drawCenteredString(font, text(state), width / 2, 54, 0xFFCF88);
        StoryArt.draw(graphics, "mcfriend_kit." + state, left + (panelWidth - art) / 2, center - art / 4,
                art, art / 2);
        var lines = font.split(hint(state), column);
        int y = center - lines.size() * 11 / 2;
        for (var line : lines) {
            graphics.drawCenteredString(font, line, textLeft + column / 2, y, 0xDDDDDD);
            y += 11;
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        if (changed()) return;
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        if (gate != null || refusal != null || emptyLibrary()) {
            drawHint(graphics, gate != null ? gate : refusal != null ? refusal : "empty_library");
        } else if (failed || busy || rows.children().isEmpty()) {
            String state = failed ? "failed" : busy || searchAt != 0 ? "loading" : online ? "empty_online" : "empty_library";
            int y = rows.children().isEmpty() ? height / 2 - 12 : height - 71;
            if (!rows.children().isEmpty()) graphics.fill(0, y - 3, width, y + 11, 0xED141414);
            for (var line : font.split(text(state), width - 36)) {
                graphics.drawCenteredString(font, line, width / 2, y, failed ? 0xFF8888 : 0xDDDDDD);
                y += 11;
            }
        }
    }

    private final class Rows extends ObjectSelectionList<Row> {
        Rows() { super(WorldPicker.this.minecraft, WorldPicker.this.width, WorldPicker.this.height, 48, WorldPicker.this.height - 58, 36); }
        @Override public int getRowWidth() { return Math.min(270, width - 22); }
        @Override protected int getScrollbarPosition() { return width / 2 + getRowWidth() / 2 + 3; }
        @Override public void setSelected(Row row) {
            super.setSelected(row);
            if (details != null) buttons();
        }
        void update() {
            setSelected(null);
            clearEntries();
            for (var card : cards) addEntry(new Row(card));
            setScrollAmount(0);
        }
    }

    private final class Row extends ObjectSelectionList.Entry<Row> {
        private final StoryCatalog.Card card;
        private boolean avatarVisible;
        private final ItemStack icon = new ItemStack(online ? Items.WRITABLE_BOOK : Items.MAP);
        Row(StoryCatalog.Card card) { this.card = card; }

        @Override public Component getNarration() {
            if (!card.available()) return text("unavailable").copy().append(". ").append(card.storyId());
            var message = Component.literal(card.title() + ", " + card.author() + ", " + card.version());
            if (avatarVisible) message.append(". ").append(text("avatar_ready"));
            return message;
        }

        @Override public boolean mouseClicked(double x, double y, int button) {
            if (button != 0) return false;
            rows.setSelected(this);
            return true;
        }

        @Override public void render(GuiGraphics g, int index, int top, int left, int width, int height,
                                     int mouseX, int mouseY, boolean hovered, float delta) {
            avatarVisible = !card.avatar().isEmpty() && images.draw(g, card.avatar(), left + 2, top + 2, 28, 28);
            if (!avatarVisible) {
                g.pose().pushPose();
                g.pose().translate(left + 2, top + 2, 0);
                g.pose().scale(1.75F, 1.75F, 1);
                g.renderItem(icon, 0, 0);
                g.pose().popPose();
            }
            int x = left + 36;
            if (!card.available()) {
                g.drawString(font, text("unavailable"), x, top + 5, 0xFFCF88);
                g.drawString(font, font.plainSubstrByWidth(card.storyId(), width - 40), x, top + 17, 0xAAAAAA);
                return;
            }
            g.drawString(font, font.plainSubstrByWidth(card.title(), width - 40), x, top + 1, 0xFFFFFF);
            g.drawString(font, font.plainSubstrByWidth(card.author() + " · " + card.version(), width - 40), x, top + 12, 0xAAAAAA);
            g.drawString(font, font.plainSubstrByWidth(card.summary(), width - 40), x, top + 23, 0x888888);
        }
    }
}
