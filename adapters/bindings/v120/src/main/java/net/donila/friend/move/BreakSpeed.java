package net.donila.friend.move;

import net.donila.friend.item.Enchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

final class BreakSpeed {
    private BreakSpeed() {}

    public static double mining(LivingEntity holder) {
        return Enchantments.efficiency(holder.getMainHandItem());
    }

    /** 1.20.1 keeps haste on the effect rather than on a block-break attribute. */
    public static double haste(LivingEntity holder) {
        double speed = 1.0;
        MobEffectInstance dig = holder.getEffect(MobEffects.DIG_SPEED);
        if (dig != null) {
            speed *= 1.0 + (dig.getAmplifier() + 1) * 0.2;
        }

        MobEffectInstance conduit = holder.getEffect(MobEffects.CONDUIT_POWER);
        if (conduit != null) {
            speed *= 1.0 + (conduit.getAmplifier() + 1) * 0.2;
        }

        return speed;
    }
}
