package net.donila.friend.storykit;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import net.donila.friend.client.StoryArt;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;

import static net.donila.friend.storykit.WorldPicker.text;

/** Details and confirmations share a native back action. */
final class KitInfo extends Screen {
    record Choice(Component label, Consumer<KitInfo> run) {}

    private final Screen parent;
    private final Component body;
    private final BooleanSupplier visible;
    private final List<Choice> choices;
    private final List<String> media;
    private final String illustration;
    private StoryImages images = new StoryImages();
    private List<FormattedCharSequence> headings, lines;
    private int top, bottom, left, mediaWidth, textX;
    private int mediaIndex, page, pages, linesPerPage;
    private boolean mediaReady;
    private boolean busy;

    KitInfo(Screen parent, Component title, Component body, Component label, Runnable action) {
        this(parent, title, body, null, () -> true, label == null ? List.of() : List.of(new Choice(label, info -> {
            info.onClose();
            action.run();
        })));
    }

    static KitInfo details(Screen parent, Component title, Component body, BooleanSupplier visible, Choice... choices) {
        return card(parent, title, body, null, visible, choices);
    }

    static KitInfo card(Screen parent, Component title, Component body, StoryCatalog.Card card,
                        BooleanSupplier visible, Choice... choices) {
        return new KitInfo(parent, title, body, card, visible, List.of(choices));
    }

    private KitInfo(Screen parent, Component title, Component body, StoryCatalog.Card card,
                    BooleanSupplier visible, List<Choice> choices) {
        super(title);
        this.parent = parent;
        this.body = body;
        this.visible = visible;
        this.choices = choices;
        this.media = card == null ? List.of() : card.media();
        this.illustration = title.getContents() instanceof TranslatableContents key ? key.getKey() : null;
    }

    @Override protected void init() {
        if (images == null) images = new StoryImages();
        int x = width / 2;
        int n = choices.size();
        int layout = Math.min(680, width - 28);
        left = x - layout / 2;
        headings = font.split(title, layout);
        top = 26 + headings.size() * 11;
        bottom = height - (n == 2 ? 66 : 42);
        mediaWidth = media.isEmpty() && illustration == null ? 0 : Math.max(160, (layout - 16) / 2);
        int column = mediaWidth == 0 ? 0 : mediaWidth + 16;
        textX = left + column + (layout - column) / 2;
        lines = font.split(body, layout - column);
        int rowHeight = font.lineHeight + 2;
        boolean overflow = lines.size() * rowHeight > bottom - top;
        linesPerPage = Math.max(1, (bottom - top - (overflow ? 24 : 0)) / rowHeight);
        pages = Math.max(1, (lines.size() + linesPerPage - 1) / linesPerPage);
        page = Math.min(page, pages - 1);
        if (busy) return;

        if (media.size() > 1) arrows(left + mediaWidth / 2, "media", delta -> {
            mediaIndex = Math.floorMod(mediaIndex + delta, media.size());
            mediaReady = false;
        });
        if (pages > 1) arrows(textX, "text", delta -> page = Math.floorMod(page + delta, pages));
        for (int i = 0; i < n; i++) {
            Choice choice = choices.get(i);
            addRenderableWidget(Button.builder(choice.label(), b -> {
                if (!busy && visible.getAsBoolean()) choice.run().accept(this);
            }).bounds(x - 151 + i * 153, height - (n == 2 ? 57 : 33), 149, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), button -> onClose())
                .bounds(n == 1 ? x + 2 : x - 100, height - 33, n == 1 ? 149 : 200, 20).build());
    }

    private void arrows(int x, String kind, IntConsumer change) {
        addRenderableWidget(Button.builder(text(kind + "_prev"), b -> change.accept(-1))
                .bounds(x - 50, bottom - 19, 22, 18).tooltip(Tooltip.create(text("previous_page"))).build());
        addRenderableWidget(Button.builder(text(kind + "_next"), b -> change.accept(1))
                .bounds(x + 28, bottom - 19, 22, 18).tooltip(Tooltip.create(text("next_page"))).build());
    }

    <T> void waitFor(CompletableFuture<T> request, BiConsumer<T, Throwable> finished) {
        busy = true;
        rebuildWidgets();
        request.whenCompleteAsync((result, error) -> {
            if (minecraft.screen != this) return;
            busy = false;
            if (visible.getAsBoolean()) finished.accept(result, error);
            else onClose();
        }, minecraft);
    }

    @Override public void tick() {
        if (!visible.getAsBoolean()) minecraft.setScreen(parent);
    }

    @Override public void removed() {
        if (images != null) images.close();
        images = null;
        mediaReady = false;
    }

    @Override public Component getNarrationMessage() {
        if (!visible.getAsBoolean()) return text("account_required");
        var message = title.copy().append(". ").append(busy ? text("loading") : body);
        if (!busy && mediaReady) message.append(". ").append(text("media_ready", mediaIndex + 1, media.size()));
        return message;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        if (!visible.getAsBoolean()) return;
        int y = 12;
        for (var line : headings) {
            graphics.drawCenteredString(font, line, width / 2, y, 0xFFFFFF);
            y += 11;
        }
        if (busy) {
            graphics.drawCenteredString(font, text("loading"), width / 2, height / 2, 0xDDDDDD);
            return;
        }

        if (!media.isEmpty()) {
            int area = bottom - top - (media.size() > 1 ? 25 : 0);
            graphics.fill(left, top, left + mediaWidth, top + area, 0x990A0B0D);
            mediaReady = images.draw(graphics, media.get(mediaIndex), left, top, mediaWidth, area);
            if (!mediaReady) graphics.drawCenteredString(font, text("no_preview"),
                    left + mediaWidth / 2, top + area / 2 - 4, 0xAAAAAA);
            if (media.size() > 1) graphics.drawCenteredString(font, (mediaIndex + 1) + " / " + media.size(),
                    left + mediaWidth / 2, bottom - 14, 0xFFFFFF);
        } else if (illustration != null) {
            int w = Math.min(mediaWidth, (bottom - top) * 2);
            StoryArt.draw(graphics, illustration, left + (mediaWidth - w) / 2,
                    (top + bottom - w / 2) / 2, w, w / 2);
        }

        int start = page * linesPerPage, end = Math.min(lines.size(), start + linesPerPage);
        int step = font.lineHeight + 2;
        y = (top + bottom - (pages > 1 ? 24 : 0) - (end - start) * step) / 2;
        for (int i = start; i < end; i++) {
            graphics.drawCenteredString(font, lines.get(i), textX, y, 0xDDDDDD);
            y += step;
        }
        if (pages > 1) graphics.drawCenteredString(font, (page + 1) + " / " + pages, textX, bottom - 14, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, delta);
    }

    @Override public boolean shouldCloseOnEsc() { return !busy; }
    @Override public void onClose() { if (!busy) minecraft.setScreen(parent); }
}
