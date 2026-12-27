package net.donila.friend.client.skills;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemStack;

/** Capture tint when an icon is extracted, before atlas submission on the render thread. */
public interface SkillItem {
    ScopedValue<Integer> TINT = ScopedValue.newInstance();

    int mcfriend$itemTint();

    static void draw(GuiGraphicsExtractor gui, ItemStack stack, float r, float g, float b, float alpha) {
        if (alpha <= 0 || stack.isEmpty()) return;
        // The item atlas is drawn using premultiplied alpha.
        int color = ARGB.colorFromFloat(alpha, r * alpha, g * alpha, b * alpha);
        ScopedValue.where(TINT, color).run(() -> gui.item(stack, 0, 0));
    }
}
