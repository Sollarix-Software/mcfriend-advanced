package net.donila.friend.client;

import net.donila.friend.McFriend;
import net.donila.friend.entity.EarStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Small scenes built from the companion model and the editor's existing forest artwork. */
public final class StoryArt {
    private static final WardrobePreview MODEL = new WardrobePreview();
    private StoryArt() {}

    public static void draw(GuiGraphics g, String key, int x, int y, int w, int h) {
        if (w < 40 || h < 36) return;
        int center = x + w / 2;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF17131C);
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFFE7BA61);
        g.blit(McFriend.id("textures/gui/okno/wardrobe.png"), x, y, w, h, 0f, 0f, 1, 1, 1, 1);
        boolean build = key.endsWith("devkit") || key.endsWith("create");
        boolean access = key.contains("account") || key.contains("scope") || key.contains("guest");
        boolean missing = key.endsWith("failed") || key.contains("unavailable") || key.endsWith("remove");
        boolean added = key.endsWith("added");
        var first = build ? Items.CRAFTING_TABLE : access ? Items.NAME_TAG : missing ? Items.SPYGLASS :
                added ? Items.BOOKSHELF : Items.MAP;
        var second = build ? Items.WRITABLE_BOOK : access ? Items.TRIPWIRE_HOOK : missing ? Items.COMPASS :
                added ? Items.ENCHANTED_BOOK : Items.COMPASS;
        int size = Math.min(w / 5, h / 3);
        int a = x + w / 6, b = x + 5 * w / 6;
        item(g, new ItemStack(first), a, y + h / 2, size);
        item(g, new ItemStack(second), b, y + h / 2, size);
        MODEL.draw(g, x + w / 4, y - 2, w / 2, h + 2, build ? 1 : access ? 3 : missing ? 2 : 0,
                build ? 2 : access ? 0 : 4, -18, center + size, y + h / 2, EarStyle.AUTO, EarStyle.IDLE, false);
    }

    private static void item(GuiGraphics g, ItemStack stack, int x, int y, int size) {
        int d = size / 2 + 3;
        g.fill(x - d, y - d, x + d, y + d, 0xFFF9D679);
        g.fill(x - d + 1, y - d + 1, x + d - 1, y + d - 1, 0xFF242334);
        g.pose().pushPose();
        g.pose().translate(x - size / 2, y - size / 2, 0);
        g.pose().scale(size / 16F, size / 16F, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }
}
