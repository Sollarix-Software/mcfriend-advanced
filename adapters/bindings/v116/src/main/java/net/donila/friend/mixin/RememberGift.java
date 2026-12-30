package net.donila.friend.mixin;

import net.donila.friend.entity.RoomClaims;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Slot.class)
abstract class RememberGift {
    @Shadow @Final private int index;

    @Inject(method = "onTakeItem", at = @At("HEAD"))
    private void mcfriend$keepsake(PlayerEntity player, ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
        Slot slot = (Slot)(Object)this;
        if (!(slot.inventory instanceof BlockEntity) || !(player.getEntityWorld() instanceof ServerWorld)) return;
        ServerWorld world = (ServerWorld)player.getEntityWorld();
        BlockEntity box = (BlockEntity)slot.inventory;
        if (box.getWorld() == world) RoomClaims.takenFromBox(world.getServer(), world.getRegistryKey().getValue().toString(),
            box.getPos().asLong(), index, player.getUuid());
    }
}
