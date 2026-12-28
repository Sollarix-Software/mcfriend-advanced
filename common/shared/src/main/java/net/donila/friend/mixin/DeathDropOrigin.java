package net.donila.friend.mixin;

import net.donila.friend.platform.GameCompat;

import java.util.UUID;
import net.donila.friend.skills.FriendshipLoot;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
abstract class DeathDropOrigin implements FriendshipLoot.DropOrigin {
    @Unique private net.donila.friend.entity.DropOrigin<ItemStack> mcfriend$drop;

    @Override public void mcfriend$markDeathOwner(UUID owner) {
        mcfriend$drop = owner == null ? null : new net.donila.friend.entity.DropOrigin<>(owner, ((ItemEntity) (Object) this).getItem().copyWithCount(1));
    }

    @Override public UUID mcfriend$deathOwner() {
        if (mcfriend$drop == null) return null;
        ItemStack current = ((ItemEntity) (Object) this).getItem();
        return current.isEmpty() ? null : mcfriend$drop.owner(current, GameCompat::same);
    }

    @Inject(method = "tryToMerge", at = @At("HEAD"), cancellable = true)
    private void mcfriend$checkOrigin(ItemEntity other, CallbackInfo callback) {
        if (!net.donila.friend.entity.DropOrigin.canMerge(mcfriend$deathOwner(), ((FriendshipLoot.DropOrigin) other).mcfriend$deathOwner())) {
            callback.cancel();
        }
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void mcfriend$saveOrigin(CompoundTag tag, CallbackInfo callback) {
        UUID owner = mcfriend$deathOwner();
        if (owner != null) tag.putUUID("McFriendDeathOwner", owner);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void mcfriend$loadOrigin(CompoundTag tag, CallbackInfo callback) {
        mcfriend$markDeathOwner(tag.hasUUID("McFriendDeathOwner") ? tag.getUUID("McFriendDeathOwner") : null);
    }
}
