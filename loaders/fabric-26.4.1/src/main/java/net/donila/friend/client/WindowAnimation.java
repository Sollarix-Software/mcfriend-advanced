package net.donila.friend.client;

import net.donila.friend.client.mixin.WindowSwing;
import net.donila.friend.client.mixin.WindowSwingValues;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;

/** Apply server snapshots only to the client-side doubles in the companion window. */
public final class WindowAnimation {
    private WindowAnimation() {}

    private static WindowSwingValues values(LivingEntity copy) {
        return (WindowSwingValues) (Object) ((WindowSwing) copy).mcfriend$windowSwing();
    }

    public static void hold(LivingEntity copy) {
        values(copy).mcfriend$previous(copy.getSwingAnimation(1.0F));
    }

    public static void update(LivingEntity copy, boolean first, float progress, boolean main) {
        WindowSwingValues values = values(copy);
        values.mcfriend$previous(first ? progress : copy.getSwingAnimation(1.0F));
        values.mcfriend$progress(progress);
        var hand = main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        var swing = SwingAnimation.DEFAULT;
        values.mcfriend$hand(progress == 0 ? null : new LivingEntity.SwingDescription(hand, swing, swing.duration()));
    }
}
