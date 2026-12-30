package net.donila.friend.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.donila.friend.module.impostor.ImpostorModule;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.TranslatableText;

@ClientOnly
public final class ImpostorScreen extends Screen {
    private static final String PREFIX = "mcfriend.impostor.";
    private final Screen parent;
    private final StoryMenu menu;
    private final List<net.minecraft.text.OrderedText> lines = new ArrayList<>();
    private int top, row;
    private boolean leaving;

    private ImpostorScreen(Screen parent, IntConsumer create, String page) {
        super(new TranslatableText(PREFIX + (page.equals("journal") ? "journal" : "title")));
        this.parent = parent;
        this.menu = new StoryMenu(this, create, page);
    }

    static boolean offer() { return StoryMenu.offer(); }
    static void confirm(Screen parent, IntConsumer create) { show(new ImpostorScreen(parent, create, "confirmation")); }
    static void settings(Screen parent) { show(new ImpostorScreen(parent, null, "settings")); }
    public static String label() { return new TranslatableText(PREFIX + "journal").getString(); }
    public static void journal() { if (ImpostorModule.view() != null) show(new ImpostorScreen(null, null, "journal")); }
    private static void show(Screen screen) { MinecraftClient.getInstance().openScreen(screen); }
    boolean inWorld() { return client.world != null; }
    boolean locked() { return ImpostorModule.locked(client.getServer()); }
    TranslatableText tr(String key, Object... args) { return new TranslatableText(PREFIX + key, args); }
    void refresh() { client.openScreen(this); }

    @Override protected void init() {
        lines.clear();
        top = Math.max(6, height / 2 - 113);
        row = top + 20;
        menu.init();
    }

    void text(String key, Object... args) {
        lines.addAll(textRenderer.wrapLines(tr(key, args), Math.min(380, width - 18)));
        row += 11 * lines.size() + 6;
    }

    void disabled(String key) { button(key, null); }

    void button(String key, Runnable action, Object... args) {
        int w = Math.min(290, width - 16);
        ButtonWidget widget = new ButtonWidget((width - w) / 2, row, w, 20, tr(key, args), b -> {
            if (action != null && !leaving) action.run();
        });
        widget.active = action != null;
        addButton(widget);
        row += 22;
    }

    @Override public void render(MatrixStack graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        drawCenteredText(graphics, textRenderer, title, width / 2, top, 0xFFFFE0AE);
        int y = top + 20;
        for (var line : lines) {
            textRenderer.drawWithShadow(graphics, line, (width - textRenderer.getWidth(line)) / 2.0F, y, menu.create == null ? 0xFFEEE8DD : 0xFFFFB098);
            y += 11;
        }
    }

    @Override public void onClose() { leaving = true; show(parent); }
}
