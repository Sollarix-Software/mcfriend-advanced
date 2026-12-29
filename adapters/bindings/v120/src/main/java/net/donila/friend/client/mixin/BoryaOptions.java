package net.donila.friend.client.mixin;

import net.donila.friend.client.ModSettingsScreen;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ClientOnly
@Mixin(OptionsScreen.class)
public abstract class BoryaOptions extends Screen {
    protected BoryaOptions(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void mcfriend$addSettings(CallbackInfo ci) {
        for (GuiEventListener widget : children()) {
            if (widget instanceof Button done && CommonComponents.GUI_DONE.equals(done.getMessage())) {
                Button.Builder settings = ModSettingsScreen.optionsButton(this, width, done);
                int buttonWidth = done.getWidth();
                done.setX(width / 2 + ModSettingsScreen.OPTIONS_GAP / 2);
                addRenderableWidget(settings
                    .bounds(width / 2 - ModSettingsScreen.OPTIONS_GAP / 2 - buttonWidth, done.getY(), buttonWidth, done.getHeight()).build());
                return;
            }
        }
    }
}
