package net.donila.friend.client.mixin;

import net.donila.friend.client.CompanionModeScreen;
import net.donila.friend.entity.CompanionMode;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.world.level.LevelSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@ClientOnly
@Mixin(CreateWorldScreen.class)
public abstract class CompanionWorldCreation {
    @Shadow private void onCreate() { throw new AssertionError(); }
    @Unique private CompanionMode.Choice mcfriend$selected;
    @Unique private int mcfriend$story;
    @Unique private boolean mcfriend$continuing;

    @Inject(method = "onCreate", at = @At("HEAD"), cancellable = true)
    private void mcfriend$prompt(CallbackInfo callback) {
        if (mcfriend$continuing) return;
        callback.cancel();
        CreateWorldScreen parent = (CreateWorldScreen) (Object) this;
        Minecraft.getInstance().setScreen(new CompanionModeScreen(parent, (choice, story) -> {
            mcfriend$story = story;
            mcfriend$selected = choice;
            mcfriend$continuing = true;
            try {
                onCreate();
            } finally {
                mcfriend$continuing = false;
            }
        }));
    }

    @Inject(method = "createLevelSettings", at = @At("RETURN"))
    private void mcfriend$apply(boolean debug, CallbackInfoReturnable<LevelSettings> result) {
        if (mcfriend$selected != null) {
            ((CompanionMode) (Object) result.getReturnValue()).mcfriend$choose(mcfriend$selected);
            ((CompanionMode) (Object) result.getReturnValue()).mcfriend$story(mcfriend$story);
        }
    }
}
