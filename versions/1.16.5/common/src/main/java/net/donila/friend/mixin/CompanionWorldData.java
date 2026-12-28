package net.donila.friend.mixin;

import com.mojang.serialization.Lifecycle;
import net.donila.friend.entity.CompanionMode;
import net.minecraft.world.level.LevelInfo;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.level.LevelProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelProperties.class)
public abstract class CompanionWorldData implements CompanionMode {
    @Unique private Choice mcfriend$mode = Choice.EXISTING;

    // Loading level.dat uses the private deserialization constructor, even for a zero-tick world.
    @Inject(method = "<init>(Lnet/minecraft/world/level/LevelInfo;Lnet/minecraft/world/gen/GeneratorOptions;Lcom/mojang/serialization/Lifecycle;)V", at = @At("RETURN"))
    private void mcfriend$newWorld(LevelInfo settings, GeneratorOptions options,
                                   Lifecycle lifecycle, CallbackInfo callback) {
        mcfriend$mode = ((CompanionMode) (Object) settings).mcfriend$choice();
    }

    @Override public Choice mcfriend$choice() { return mcfriend$mode; }
    @Override public void mcfriend$choose(Choice choice) { mcfriend$mode = choice; }
}
