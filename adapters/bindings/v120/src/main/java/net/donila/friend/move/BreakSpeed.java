package net.donila.friend.move;

import net.minecraft.world.entity.LivingEntity;

final class BreakSpeed {
    private BreakSpeed() {}

    public static double mining(LivingEntity holder) {
        // This version has no holder attribute. Breaking accounts for each tool separately.
        return 0.0;
    }

    // BLOCK_BREAK_SPEED was added later. Potion effects are applied in Breaking.
    public static double blockSpeed(LivingEntity holder) {
        return 1.0;
    }
}
