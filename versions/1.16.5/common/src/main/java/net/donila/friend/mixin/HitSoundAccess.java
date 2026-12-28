package net.donila.friend.mixin;

import net.minecraft.sound.BlockSoundGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BlockSoundGroup.class)
public interface HitSoundAccess {
    @Accessor("hitSound") net.minecraft.sound.SoundEvent mcfriend$hitSound();
}
