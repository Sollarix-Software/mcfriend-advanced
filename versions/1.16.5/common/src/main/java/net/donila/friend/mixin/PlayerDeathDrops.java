package net.donila.friend.mixin;

import net.donila.friend.skills.FriendshipLoot;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(PlayerInventory.class)
public abstract class PlayerDeathDrops {
    @Redirect(method = "dropAll", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/entity/player/PlayerEntity;dropItem(Lnet/minecraft/item/ItemStack;ZZ)Lnet/minecraft/entity/ItemEntity;"))
    private ItemEntity mcfriendDeathDrop(PlayerEntity player, ItemStack stack, boolean random, boolean retain) {
        ItemEntity drop = player.dropItem(stack, random, retain);
        if (drop != null && !player.isAlive()) FriendshipLoot.remember(player, drop);
        return drop;
    }
}
