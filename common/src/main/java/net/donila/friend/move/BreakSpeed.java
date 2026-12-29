package net.donila.friend.move;

import net.donila.friend.item.Enchantments;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

final class BreakSpeed {
    private BreakSpeed() {}

    public static double mining(LivingEntity holder) {
        AttributeInstance attribute = holder.getAttribute(Attributes.MINING_EFFICIENCY);
        // The native value already contains Efficiency from the equipped item.
        return attribute == null ? 0.0 : attribute.getValue() - Enchantments.efficiency(holder.getMainHandItem());
    }

    public static double blockSpeed(LivingEntity holder) {
        return value(holder, Attributes.BLOCK_BREAK_SPEED, 1.0);
    }

    private static double value(LivingEntity holder, Holder<Attribute> what, double fallback) {
        AttributeInstance instance = holder.getAttribute(what);
        return instance == null ? fallback : instance.getValue();
    }
}
