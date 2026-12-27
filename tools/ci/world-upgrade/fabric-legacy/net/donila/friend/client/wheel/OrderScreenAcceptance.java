package net.donila.friend.client.wheel;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;

public final class OrderScreenAcceptance {
    public static void open(MinecraftClient game) {
        CraftingOrderScreen screen = new CraftingOrderScreen();
        game.openScreen(screen);
        TextFieldWidget item = (TextFieldWidget) screen.children().get(0);
        TextFieldWidget count = (TextFieldWidget) screen.children().get(1);
        ButtonWidget start = (ButtonWidget) screen.children().get(2);
        if (start.active) throw new IllegalStateException("empty order");
        item.setText("minecraft:stick");
        if (!start.active) throw new IllegalStateException("default count");
        count.setText("65");
        if (start.active) throw new IllegalStateException("oversized order");
        count.setText("64");
        if (!start.active) throw new IllegalStateException("full stack");
    }

    public static boolean visible(MinecraftClient game) {
        return game.currentScreen instanceof CraftingOrderScreen;
    }
}
