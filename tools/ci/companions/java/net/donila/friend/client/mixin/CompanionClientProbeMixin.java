package net.donila.friend.client.mixin;

import net.donila.friend.client.CompanionClientProbe;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class CompanionClientProbeMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void mcfriend$probe(CallbackInfo callback) {
        CompanionClientProbe.tick((Minecraft)(Object)this);
    }
}
