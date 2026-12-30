package net.donila.friend.mixin;

import net.donila.friend.task.Pastimes;
import net.donila.friend.task.PlayBindings;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.projectile.FishingBobberEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Observe only stacks produced by reeling in a hook, never drops or arbitrary inventory changes. */
@Mixin(FishingBobberEntity.class)
abstract class ObserveFishing {
    @ModifyArg(method = "use", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/World;spawnEntity(Lnet/minecraft/entity/Entity;)Z"), index = 0)
    private Entity mcfriend$observeCatch(Entity drop) {
        if (drop instanceof ItemEntity) {
            FishingBobberEntity hook = (FishingBobberEntity)(Object)this;
            Pastimes.caught(hook.getPlayerOwner(), PlayBindings.itemId(((ItemEntity)drop).getStack()));
        }
        return drop;
    }
}
