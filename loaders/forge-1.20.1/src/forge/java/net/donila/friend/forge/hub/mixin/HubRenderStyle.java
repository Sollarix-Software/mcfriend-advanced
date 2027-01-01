package net.donila.friend.forge.hub.mixin;

import net.donila.friend.client.BoryaSkins;
import net.donila.friend.client.HubWardrobePreview;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.forge.hub.HubPresence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only the active render pass sees the override. Entity data and world saves are untouched. */
@Mixin(value = BoryaEntity.class, remap = false)
abstract class HubRenderStyle {
    @Inject(method = "baseSkin", at = @At("HEAD"), cancellable = true)
    private void mcfriend$hubSkin(CallbackInfoReturnable<Integer> result) {
        var look = HubPresence.rendered((BoryaEntity) (Object) this);
        if (look != null) result.setReturnValue(BoryaSkins.byKey(look.skin()).id());
    }

    @Inject(method = "scarf", at = @At("HEAD"), cancellable = true)
    private void mcfriend$hubScarf(CallbackInfoReturnable<String> result) {
        var look = HubPresence.rendered((BoryaEntity) (Object) this);
        if (look != null) result.setReturnValue("none".equals(look.scarf()) ? "" : look.scarf());
    }

    @Inject(method = "earStyle()I", at = @At("HEAD"), cancellable = true)
    private void mcfriend$hubEars(CallbackInfoReturnable<Integer> result) {
        var look = HubPresence.rendered((BoryaEntity) (Object) this);
        if (look != null) result.setReturnValue(HubWardrobePreview.ears(look));
    }
}
