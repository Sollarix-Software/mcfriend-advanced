package net.donila.friend.move;

import net.donila.friend.item.Enchantments;
import net.minecraft.world.entity.LivingEntity;

final class BreakSpeed {
    private BreakSpeed() {}

    public static double mining(LivingEntity holder) {
        return Enchantments.efficiency(holder.getMainHandItem());
    }

    // BLOCK_BREAK_SPEED was added later. Potion effects are applied in Breaking.
    public static double blockSpeed(LivingEntity holder) {
        return 1.0;
    }
}
