package net.donila.friend.forge.hub.mixin;

import java.util.UUID;
import net.donila.friend.entity.PlayerRelations;
import net.donila.friend.forge.hub.HubBond;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerRelations.class, remap = false)
abstract class HubRelationEvents {
    @Inject(method = "restore", at = @At("RETURN"))
    private void mcfriend$stored(UUID player, double score, long seen, long gift, long now, CallbackInfo ci) {
        HubBond.restored((PlayerRelations) (Object) this, player, score);
    }

    @Inject(method = "clear", at = @At("HEAD"))
    private void mcfriend$clear(CallbackInfo ci) {
        HubBond.cleared((PlayerRelations) (Object) this);
    }

    @Inject(method = "gift", at = @At("RETURN"))
    private void mcfriend$gift(UUID player, boolean food, long now, CallbackInfo ci) {
        HubBond.action((PlayerRelations) (Object) this, player, food ? "fed" : "gift");
    }

    @Inject(method = "hit", at = @At("RETURN"))
    private void mcfriend$hit(UUID player, long now, CallbackInfo ci) {
        HubBond.action((PlayerRelations) (Object) this, player, "hit");
    }

    @Inject(method = "rescued", at = @At("RETURN"))
    private void mcfriend$rescued(UUID player, CallbackInfo ci) {
        HubBond.action((PlayerRelations) (Object) this, player, "rescued");
    }

    @Inject(method = "apologized", at = @At("RETURN"))
    private void mcfriend$apologized(UUID player, CallbackInfo ci) {
        HubBond.action((PlayerRelations) (Object) this, player, "apologized");
    }
}
