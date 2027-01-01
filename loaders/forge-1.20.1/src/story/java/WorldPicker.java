package net.donila.friend.storykit;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;

import net.donila.friend.forge.hub.HubAccount;
import net.donila.friend.story.StoryHost;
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
    private boolean loaded;
    private String cursor;
    private String query = "";
    private int generation;
    private boolean busy;
    private boolean failed;
    private EditBox search;
    private Rows rows;
    private Button details, more, refresh, submit;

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
        // ObjectSelectionList also paints the areas above and below its viewport.
        // Draw it before every control, including the header and search field.
        rows = addRenderableWidget(new Rows());
        addRenderableWidget(mode(width, title, text(online ? "worlds" : "workshop"),
                () -> minecraft.setScreen(online ? worlds : new WorldPicker(worlds, true))));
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
        submit = addRenderableWidget(Button.builder(text("search"), b -> reload(false))
                .bounds(x - 150, height - 52, online ? 98 : 148, 20).build());
        more = addRenderableWidget(Button.builder(text("more"), b -> reload(true))
                .bounds(x - 49, height - 52, 98, 20).build());
        refresh = addRenderableWidget(Button.builder(text("refresh"), b -> reload(false))
                .bounds(x + (online ? 52 : 2), height - 52, online ? 98 : 148, 20).build());
        details = addRenderableWidget(Button.builder(text("details"), b -> showSelected())
                .bounds(x - 150, height - 28, 148, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose())
                .bounds(x + 2, height - 28, 148, 20).build());
        search.setResponder(value -> {
            if (!online) rows.update();
            buttons();
        });
        setInitialFocus(search);
        rows.update();
        if (!loaded && !busy) reload(false);
        buttons();
    }

    @Override public void removed() {
        generation++;
        busy = false;
    }

    private void buttons() {
        submit.active = refresh.active = !busy;
        more.active = !busy && cursor != null && search.getValue().strip().equals(query);
        more.visible = online;
        details.active = !busy && rows.getSelected() != null;
    }

    private void reload(boolean append) {
        if (busy) return;
        if (!append) {
            query = search.getValue().strip();
            cursor = null;
            cards.clear();
            loaded = false;
            rows.update();
        }
        String page = cursor;
        String term = query;
        var folder = minecraft.gameDirectory.toPath();
        String language = minecraft.getLanguageManager().getSelected();
        int request = ++generation;
        busy = true;
        failed = false;
        buttons();
        CompletableFuture.supplyAsync(() -> {
            try {
                return online ? StoryCatalog.workshop(language, term, page) : StoryCatalog.installed(folder);
            } catch (IOException error) {
                throw new CompletionException(error);
            }
        }).whenCompleteAsync((result, error) -> {
            if (request != generation || minecraft.screen != this) return;
            busy = false;
            failed = error != null;
            if (!failed) {
                cards.addAll(result.items());
                cursor = result.nextCursor();
                loaded = true;
                rows.update();
            }
            buttons();
        }, minecraft);
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (key == 257 || key == 335) {
            if (search.isFocused()) { reload(false); return true; }
            if (getFocused() == rows) { showSelected(); return true; }
        }
        return super.keyPressed(key, scan, mods);
    }

    private void showSelected() {
        Row selected = rows.getSelected();
        if (selected == null || busy) return;
        var card = selected.card;
        minecraft.setScreen(new KitInfo(this, Component.literal(card.title()), Component.literal(card.author()
                + " · " + card.version() + "\n\n" + card.summary()), online ? null : text("play"),
                () -> authorize(account -> minecraft.setScreen(new KitInfo(this, text("play"),
                        text("not_playable"), null, null)))));
    }

    private void createMap() {
        if (StoryHost.active().orElseThrow().descriptor().kind() == StoryHost.Kind.DEVKIT) {
            authorize(account -> Creation.open(this, account));
        } else {
            Creation.open(this, null);
        }
    }

    private void authorize(Consumer<HubAccount> action) {
        if (busy) return;
        HubAccount account = HubAccount.current();
        if (account == null) { requireAccount(); return; }
        int request = ++generation;
        busy = true;
        buttons();
        account.verify().whenCompleteAsync((valid, error) -> {
            if (generation != request || minecraft.screen != this) return;
            busy = false;
            buttons();
            if (error == null && Boolean.TRUE.equals(valid) && account.active()) action.accept(account);
            else requireAccount();
        }, minecraft);
    }

    private void requireAccount() {
        minecraft.setScreen(new KitInfo(this, text("account_required"), text("account_hint"),
                HubAccount.canLink() ? text("link") : null, () -> HubAccount.link(this)));
    }

    @Override public void onClose() { minecraft.setScreen(worlds); }

    @Override public Component getNarrationMessage() {
        var message = title.copy();
        if (failed || busy || (rows != null && rows.children().isEmpty())) {
            message.append(". ").append(text(failed ? "failed" : busy ? "loading" : online ? "empty_online" : "empty_local"));
        }
        if (rows != null) for (Row row : rows.children()) message.append(". ").append(row.getNarration());
        return message;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, 8, 0xFFFFFF);
        if (failed || busy || rows.children().isEmpty()) {
            String state = failed ? "failed" : busy ? "loading" : online ? "empty_online" : "empty_local";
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
            String term = search.getValue().strip().toLowerCase(Locale.ROOT);
            for (var card : cards) {
                if (online || (card.title() + " " + card.author()).toLowerCase(Locale.ROOT).contains(term)) {
                    addEntry(new Row(card));
                }
            }
            setScrollAmount(0);
        }
    }

    private final class Row extends ObjectSelectionList.Entry<Row> {
        private final StoryCatalog.Card card;
        private final ItemStack icon = new ItemStack(online ? Items.WRITABLE_BOOK : Items.MAP);
        Row(StoryCatalog.Card card) { this.card = card; }

        @Override public Component getNarration() {
            return Component.literal(card.title() + ", " + card.author() + ", " + card.version());
        }

        @Override public boolean mouseClicked(double x, double y, int button) {
            if (button != 0) return false;
            rows.setSelected(this);
            return true;
        }

        @Override public void render(GuiGraphics g, int index, int top, int left, int width, int height,
                                     int mouseX, int mouseY, boolean hovered, float delta) {
            g.pose().pushPose();
            g.pose().translate(left + 2, top + 2, 0);
            g.pose().scale(1.75F, 1.75F, 1);
            g.renderItem(icon, 0, 0);
            g.pose().popPose();
            int x = left + 36;
            g.drawString(font, font.plainSubstrByWidth(card.title(), width - 40), x, top + 1, 0xFFFFFF);
            g.drawString(font, font.plainSubstrByWidth(card.author() + " · " + card.version(), width - 40), x, top + 12, 0xAAAAAA);
            g.drawString(font, font.plainSubstrByWidth(card.summary(), width - 40), x, top + 23, 0x888888);
        }
    }
}
