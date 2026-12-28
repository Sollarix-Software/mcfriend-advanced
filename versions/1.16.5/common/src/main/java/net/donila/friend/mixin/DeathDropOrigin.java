package net.donila.friend.mixin;

import java.util.UUID;
import net.donila.friend.entity.BoryaSack;
import net.donila.friend.skills.FriendshipLoot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class DeathDropOrigin implements FriendshipLoot.Origin {
    @Unique private net.donila.friend.entity.DropOrigin<ItemStack> mcfriendDrop;

    @Override public void mcfriendMark(UUID owner) {
        mcfriendDrop = owner == null ? null : new net.donila.friend.entity.DropOrigin<>(owner, ((ItemEntity) (Object) this).getStack().copy());
    }

    @Override public UUID mcfriendOrigin() {
        if (mcfriendDrop == null) return null;
        UUID owner = mcfriendDrop.owner(((ItemEntity) (Object) this).getStack(), BoryaSack::canMerge);
        if (owner == null) mcfriendDrop = null;
        return owner;
    }

    @Inject(method = "tryMerge(Lnet/minecraft/entity/ItemEntity;)V", at = @At("HEAD"), cancellable = true)
    private void mcfriendMerge(ItemEntity other, CallbackInfo ci) {
        if (!net.donila.friend.entity.DropOrigin.canMerge(mcfriendOrigin(), FriendshipLoot.origin(other))) ci.cancel();
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void mcfriendSave(NbtCompound tag, CallbackInfo ci) {
        UUID owner = mcfriendOrigin();
        if (owner != null) tag.putUuid("McFriendDeathOwner", owner);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void mcfriendRead(NbtCompound tag, CallbackInfo ci) {
        mcfriendMark(tag.containsUuid("McFriendDeathOwner") ? tag.getUuid("McFriendDeathOwner") : null);
    }
}
