package net.donila.friend.platform;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

public final class FabricPortFood {
    private FabricPortFood() {}

    public static List<MobEffectInstance> effects(ItemStack stack) {
        var food = stack.get(DataComponents.CONSUMABLE);
        if (food == null) return List.of();
        return food.onConsumeEffects().stream()
            .filter(ApplyStatusEffectsConsumeEffect.class::isInstance)
            .map(ApplyStatusEffectsConsumeEffect.class::cast)
            .flatMap(effect -> effect.effects().stream()).toList();
    }

    public static ItemStack remainder(ItemStack stack) {
        var result = stack.get(DataComponents.USE_REMAINDER);
        return result == null ? ItemStack.EMPTY : result.convertInto().create();
    }
}
