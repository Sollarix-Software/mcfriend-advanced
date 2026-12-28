package net.donila.friend.mixin;

import net.minecraft.entity.vehicle.TntMinecartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TntMinecartEntity.class)
public interface CartTimerAccess {
    @Accessor("fuseTicks") int mcfriend$fuseTicks();
}
