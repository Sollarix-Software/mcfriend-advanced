package net.donila.friend.mixin;

import net.donila.friend.task.Pastimes;
import net.donila.friend.task.PlayBindings;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Observe only stacks produced by reeling in a hook, never drops or arbitrary inventory changes. */
@Mixin(FishingHook.class)
abstract class ObserveFishing {
    @ModifyArg(method = "retrieve", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"), index = 0)
    private Entity mcfriend$observeCatch(Entity drop) {
        if (drop instanceof ItemEntity) {
            FishingHook hook = (FishingHook)(Object)this;
            Pastimes.caught(hook.getPlayerOwner(), PlayBindings.itemId(((ItemEntity)drop).getItem()));
        }
        return drop;
    }
}
