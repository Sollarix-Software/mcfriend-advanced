package net.donila.friend.mixin;

import net.minecraft.entity.mob.CreeperEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CreeperEntity.class)
public interface CreeperTimerAccess {
    @Accessor("currentFuseTime") int mcfriend$currentFuseTime();
    @Accessor("fuseTime") int mcfriend$fuseTime();
}
