package net.donila.friend.mixin;

import net.minecraft.entity.effect.StatusEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(StatusEffect.class)
public interface EffectTypeAccess {
    @Accessor("type") net.minecraft.entity.effect.StatusEffectType mcfriend$type();
}
