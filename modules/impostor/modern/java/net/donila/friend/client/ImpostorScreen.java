package net.donila.friend.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.donila.friend.module.impostor.ImpostorModule;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

@ClientOnly
public final class ImpostorScreen extends SettingsBase {
    private static final String PREFIX = "mcfriend.impostor.";
    private final Screen parent;
    private final StoryMenu menu;
    private final List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
    private int top, row;
    private boolean leaving;

    private ImpostorScreen(Screen parent, IntConsumer create, String page) {
        super(Component.translatable(PREFIX + (page.equals("journal") ? "journal" : "title")));
        this.parent = parent;
        this.menu = new StoryMenu(this, create, page);
    }

    static boolean offer() { return StoryMenu.offer(); }
    static void confirm(Screen parent, IntConsumer create) { show(new ImpostorScreen(parent, create, "confirmation")); }
    static void settings(Screen parent) { show(new ImpostorScreen(parent, null, "settings")); }
    public static String label() { return Component.translatable(PREFIX + "journal").getString(); }
    public static void journal() { if (ImpostorModule.view() != null) show(new ImpostorScreen(null, null, "journal")); }
    private static void show(Screen screen) { Minecraft.getInstance().setScreen(screen); }
    boolean inWorld() { return minecraft.level != null; }
    boolean locked() { return ImpostorModule.locked(minecraft.getSingleplayerServer()); }
    Component tr(String key, Object... args) { return Component.translatable(PREFIX + key, args); }
    void refresh() { rebuildWidgets(); }

    @Override protected void init() {
        lines.clear();
        top = Math.max(6, height / 2 - 113);
        row = top + 20;
        menu.init();
    }

    void text(String key, Object... args) {
        lines.addAll(font.split(tr(key, args), Math.min(380, width - 18)));
        row += 11 * lines.size() + 6;
    }

    void disabled(String key) { button(key, null); }

    void button(String key, Runnable action, Object... args) {
        int w = Math.min(290, width - 16);
        Button widget = Button.builder(tr(key, args), b -> {
            if (action != null && !leaving) action.run();
        }).bounds((width - w) / 2, row, w, 20).build();
        widget.active = action != null;
        addRenderableWidget(widget);
        row += 22;
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        prepareBackground(graphics);
        super.render(graphics, mouseX, mouseY, delta);
        graphics.drawCenteredString(font, title, width / 2, top, 0xFFFFE0AE);
        int y = top + 20;
        for (var line : lines) {
            graphics.drawCenteredString(font, line, width / 2, y, menu.create == null ? 0xFFEEE8DD : 0xFFFFB098);
            y += 11;
        }
    }

    @Override public void onClose() { leaving = true; show(parent); }
}
