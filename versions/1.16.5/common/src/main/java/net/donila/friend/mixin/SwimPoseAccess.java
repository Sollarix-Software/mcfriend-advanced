package net.donila.friend.mixin;

import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface SwimPoseAccess {
    @Accessor("leaningPitch") float mcfriend$leaningPitch();
}
