package net.donila.friend.mixin;

import net.donila.friend.entity.RoomClaims;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only an actual player taking a gift is attributable. Never blame a nearby player for a hopper. */
@Mixin(Slot.class)
abstract class RememberGift {
    @Inject(method = "onTake", at = @At("HEAD"))
    private void mcfriend$keepsake(Player player, ItemStack stack, CallbackInfo ci) {
        Slot slot = (Slot)(Object)this;
        if (!(slot.container instanceof BlockEntity box) || !(player.level() instanceof ServerLevel level)) return;
        if (box.getLevel() == level) RoomClaims.takenFromBox(level.getServer(), level.dimension().location().toString(),
            box.getBlockPos().asLong(), slot.getContainerSlot(), player.getUUID());
    }
}
