package net.donila.friend.client.mixin;

import net.donila.friend.McFriend;
import net.donila.friend.client.ModSettingsScreen;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@ClientOnly
@Mixin(TitleScreen.class)
public abstract class BoryaOptions extends Screen {
    protected BoryaOptions(Text title) { super(title); }

    @Inject(method = "init", at = @At("TAIL"))
    private void mcfriend$addSettings(CallbackInfo ci) {
        int x = width / 2 - 124, y = height / 4 + 48;
        for (Element widget : children()) {
            if (widget instanceof ButtonWidget) {
                ButtonWidget play = (ButtonWidget)widget;
                if (play.getMessage().equals(new TranslatableText("menu.singleplayer"))) {
                    x = play.x - 24;
                    y = play.y;
                    break;
                }
            }
        }
        Text icon = new LiteralText("\uE001").setStyle(Style.EMPTY.withFont(McFriend.id("wardrobe")));
        addButton(new ButtonWidget(Math.max(2, x), y, 20, 20, icon,
            button -> client.openScreen(new ModSettingsScreen(this)),
            (button, matrices, mouseX, mouseY) ->
                renderTooltip(matrices, new TranslatableText("mcfriend.settings.title"), mouseX, mouseY)));
    }
}
