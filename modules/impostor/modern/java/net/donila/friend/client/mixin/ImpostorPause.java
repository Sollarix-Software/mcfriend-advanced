package net.donila.friend.client.mixin;

import net.donila.friend.module.impostor.ImpostorModule;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
public abstract class ImpostorPause extends Screen {
    protected ImpostorPause(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void mcfriend$lockButton(CallbackInfo ci) {
        if (!ImpostorModule.locked(minecraft.getSingleplayerServer())) return;
        for (Object widget : children()) {
            if (widget instanceof Button button && Component.translatable("menu.shareToLan").getString().equals(button.getMessage().getString())) {
                button.active = false;
                button.setTooltip(Tooltip.create(Component.translatable("mcfriend.impostor.lan")));
            }
        }
    }
}
