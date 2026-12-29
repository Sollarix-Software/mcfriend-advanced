package net.donila.friend.client;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

/** The preview uses the pre-SwingState interpolation fields through 1.21.11. */
public final class WindowAnimation {
    private WindowAnimation() {}

    public static void hold(LivingEntity copy) {
        copy.oAttackAnim = copy.attackAnim;
    }

    public static void update(LivingEntity copy, boolean first, float progress, boolean main) {
        copy.oAttackAnim = first ? progress : copy.attackAnim;
        copy.attackAnim = progress;
        copy.swingingArm = main ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        copy.swinging = progress != 0;
    }
}
