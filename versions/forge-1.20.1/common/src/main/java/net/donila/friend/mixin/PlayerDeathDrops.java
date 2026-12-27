package net.donila.friend.mixin;

import net.donila.friend.skills.FriendshipLoot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerDeathDrops {
    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("RETURN"))
    private void mcfriend$rememberDeathDrop(ItemStack stack, boolean random, boolean trace,
            CallbackInfoReturnable<ItemEntity> result) {
        if ((Object) this instanceof ServerPlayer player && !player.isAlive() && result.getReturnValue() != null) {
            FriendshipLoot.rememberDeathDrop(player, result.getReturnValue());
        }
    }
}
