package net.donila.friend.forge.hub.mixin;

import net.donila.friend.forge.hub.HubPresence;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
abstract class HubTabIcon {
    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void mcfriend$hubIcon(PlayerInfo row, CallbackInfoReturnable<Component> result) {
        if (HubPresence.tab(row) == null) return;
        var icon = Component.literal("\ue001").withStyle(Style.EMPTY.withFont(new ResourceLocation("mcfriend_hub", "tab")));
        result.setReturnValue(Component.empty().append(icon).append(" ").append(result.getReturnValue()));
    }
}
