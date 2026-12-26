package net.donila.friend.mixin;

import java.util.function.BooleanSupplier;
import net.donila.friend.skills.CompanionServerProbe;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
abstract class CompanionServerProbeMixin {
    @Inject(method = "tickServer", at = @At("TAIL"))
    private void mcfriend$probe(BooleanSupplier time, CallbackInfo callback) {
        CompanionServerProbe.tick((MinecraftServer)(Object)this);
    }
}
