package net.donila.friend.client.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.SwingState.class)
public interface WindowSwingValues {
    @Accessor("oldAnimation")
    void mcfriend$previous(float animation);

    @Accessor("animation")
    void mcfriend$progress(float animation);

    @Accessor("currentSwing")
    void mcfriend$hand(LivingEntity.SwingDescription description);
}
