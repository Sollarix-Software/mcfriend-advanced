package net.donila.friend.client.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.client.ModSettingsScreen;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ClientOnly
@Mixin(TitleScreen.class)
public abstract class BoryaOptions extends Screen {
    protected BoryaOptions(Component title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void mcfriend$addSettings(CallbackInfo ci) {
        int x = width / 2 - 124;
        int y = height / 4 + 48;
        for (var widget : children()) {
            if (widget instanceof Button play && play.getMessage().equals(Component.translatable("menu.singleplayer"))) {
                x = play.getX() - 24;
                y = play.getY();
                break;
            }
        }
        Component icon = Component.literal("\uE001").withStyle(Style.EMPTY.withFont(McFriend.id("wardrobe")));
        addRenderableWidget(Button.builder(icon, button -> minecraft.setScreen(new ModSettingsScreen(this)))
            .bounds(Math.max(2, x), y, 20, 20)
            .tooltip(Tooltip.create(Component.translatable("mcfriend.settings.title"))).build());
    }
}
