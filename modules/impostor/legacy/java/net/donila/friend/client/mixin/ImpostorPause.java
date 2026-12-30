package net.donila.friend.client.mixin;

import net.donila.friend.module.impostor.ImpostorModule;
import net.minecraft.client.gui.screen.GameMenuScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameMenuScreen.class)
public abstract class ImpostorPause extends Screen {
    protected ImpostorPause(Text title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void mcfriend$lockButton(CallbackInfo ci) {
        if (!ImpostorModule.locked(client.getServer())) return;
        for (Object widget : children()) {
            if (!(widget instanceof ButtonWidget)) continue;
            ButtonWidget button = (ButtonWidget) widget;
            if (new TranslatableText("menu.shareToLan").getString().equals(button.getMessage().getString())) {
                button.active = false;
                mcfriend$disabled = button;
            }
        }
    }

    @org.spongepowered.asm.mixin.Unique private ButtonWidget mcfriend$disabled;

    @Inject(method = "render", at = @At("TAIL"))
    private void mcfriend$hint(MatrixStack stack, int x, int y, float partial, CallbackInfo ci) {
        if (mcfriend$disabled != null && mcfriend$disabled.isMouseOver(x, y)) {
            renderOrderedTooltip(stack, textRenderer.wrapLines(new TranslatableText("mcfriend.impostor.lan"), 180), x, y);
        }
    }
}
