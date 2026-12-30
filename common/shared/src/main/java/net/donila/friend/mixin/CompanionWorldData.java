package net.donila.friend.mixin;

import com.mojang.serialization.Lifecycle;
import net.donila.friend.entity.CompanionMode;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.storage.PrimaryLevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PrimaryLevelData.class)
public abstract class CompanionWorldData implements CompanionMode {
    @Unique private int mcfriend$story;
    @Override public int mcfriend$story() { return mcfriend$story; }
    @Override public void mcfriend$story(int difficulty) { mcfriend$story = difficulty; }

    @Unique private Choice mcfriend$mode = Choice.EXISTING;

    // Loading level.dat uses the private deserialization constructor, even for a zero-tick world.
    @Inject(method = "<init>(Lnet/minecraft/world/level/LevelSettings;Lnet/minecraft/world/level/levelgen/WorldOptions;Lnet/minecraft/world/level/storage/PrimaryLevelData$SpecialWorldProperty;Lcom/mojang/serialization/Lifecycle;)V", at = @At("RETURN"))
    private void mcfriend$newWorld(LevelSettings settings, WorldOptions options, PrimaryLevelData.SpecialWorldProperty property,
                                   Lifecycle lifecycle, CallbackInfo callback) {
        mcfriend$story = ((CompanionMode) (Object) settings).mcfriend$story();
        mcfriend$mode = ((CompanionMode) (Object) settings).mcfriend$choice();
    }

    @Override public Choice mcfriend$choice() { return mcfriend$mode; }
    @Override public void mcfriend$choose(Choice choice) { mcfriend$mode = choice; }
}
