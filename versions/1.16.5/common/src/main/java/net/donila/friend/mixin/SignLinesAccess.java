package net.donila.friend.mixin;

import net.minecraft.block.entity.SignBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SignBlockEntity.class)
public interface SignLinesAccess {
    @Accessor("texts") net.minecraft.text.Text[] mcfriend$texts();
}
