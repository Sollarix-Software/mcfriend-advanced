package net.donila.friend.client.mixin;

import net.donila.friend.client.CompanionModeScreen;
import net.donila.friend.entity.CompanionMode;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.world.level.LevelInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@ClientOnly
@Mixin(CreateWorldScreen.class)
public abstract class CompanionWorldCreation {
    @Shadow private void createLevel() { throw new AssertionError(); }
    @Unique private CompanionMode.Choice mcfriend$selected;
    @Unique private int mcfriend$story;
    @Unique private boolean mcfriend$continuing;

    @Inject(method = "createLevel", at = @At("HEAD"), cancellable = true)
    private void mcfriend$prompt(CallbackInfo callback) {
        if (mcfriend$continuing) return;
        callback.cancel();
        CreateWorldScreen parent = (CreateWorldScreen) (Object) this;
        MinecraftClient.getInstance().openScreen(new CompanionModeScreen(parent, (choice, story) -> {
            mcfriend$story = story;
            mcfriend$selected = choice;
            mcfriend$continuing = true;
            try {
                createLevel();
            } finally {
                mcfriend$continuing = false;
            }
        }));
    }

    @ModifyArg(method = "createLevel", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/MinecraftClient;createWorld(Ljava/lang/String;Lnet/minecraft/world/level/LevelInfo;Lnet/minecraft/util/registry/DynamicRegistryManager$Impl;Lnet/minecraft/world/gen/GeneratorOptions;)V"), index = 1)
    private LevelInfo mcfriend$apply(LevelInfo settings) {
        if (mcfriend$selected != null) ((CompanionMode) (Object) settings).mcfriend$choose(mcfriend$selected);
        if (mcfriend$selected != null) ((CompanionMode) (Object) settings).mcfriend$story(mcfriend$story);
        return settings;
    }
}
