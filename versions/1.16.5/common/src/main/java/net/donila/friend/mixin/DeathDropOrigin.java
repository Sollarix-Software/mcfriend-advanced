package net.donila.friend.mixin;

import java.util.Objects;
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
    @Unique private UUID mcfriendOwner;
    @Unique private ItemStack mcfriendSample = ItemStack.EMPTY;

    @Override public void mcfriendMark(UUID owner) {
        mcfriendOwner = owner;
        mcfriendSample = owner == null ? ItemStack.EMPTY : ((ItemEntity) (Object) this).getStack().copy();
    }

    @Override public UUID mcfriendOrigin() {
        if (mcfriendOwner != null && !BoryaSack.canMerge(mcfriendSample, ((ItemEntity) (Object) this).getStack()))
            mcfriendMark(null);
        return mcfriendOwner;
    }

    @Inject(method = "tryMerge(Lnet/minecraft/entity/ItemEntity;)V", at = @At("HEAD"), cancellable = true)
    private void mcfriendMerge(ItemEntity other, CallbackInfo ci) {
        if (!Objects.equals(mcfriendOrigin(), FriendshipLoot.origin(other))) ci.cancel();
    }

    @Inject(method = "writeCustomDataToNbt", at = @At("TAIL"))
    private void mcfriendSave(NbtCompound tag, CallbackInfo ci) {
        if (mcfriendOrigin() != null) tag.putUuid("McFriendDeathOwner", mcfriendOwner);
    }

    @Inject(method = "readCustomDataFromNbt", at = @At("TAIL"))
    private void mcfriendRead(NbtCompound tag, CallbackInfo ci) {
        mcfriendMark(tag.containsUuid("McFriendDeathOwner") ? tag.getUuid("McFriendDeathOwner") : null);
    }
}
