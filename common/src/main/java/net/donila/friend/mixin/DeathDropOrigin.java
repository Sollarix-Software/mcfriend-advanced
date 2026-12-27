package net.donila.friend.mixin;

import java.util.Objects;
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
    @Unique private UUID mcfriend$owner;
    @Unique private ItemStack mcfriend$sample;

    @Override
    public void mcfriend$markDeathOwner(UUID owner) {
        mcfriend$owner = owner;
        mcfriend$sample = owner == null ? null : ((ItemEntity) (Object) this).getItem().copyWithCount(1);
    }

    @Override
    public UUID mcfriend$deathOwner() {
        if (mcfriend$owner == null) return null;
        ItemStack current = ((ItemEntity) (Object) this).getItem();
        return !current.isEmpty() && ItemStack.isSameItemSameComponents(mcfriend$sample, current)
                ? mcfriend$owner : null;
    }

    // Only stacks with identical provenance may share a surviving entity.
    @Inject(method = "tryToMerge", at = @At("HEAD"), cancellable = true)
    private void mcfriend$checkOrigin(ItemEntity other, CallbackInfo callback) {
        if (!Objects.equals(mcfriend$deathOwner(), ((FriendshipLoot.DropOrigin) other).mcfriend$deathOwner())) {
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
