package net.donila.friend.forge.hub.mixin;

import net.donila.friend.entity.FriendEntity;
import net.donila.friend.entity.WalkingState;
import net.donila.friend.forge.hub.HubCloud;
import net.donila.friend.mind.Settings;
import net.donila.friend.settings.HitReactions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// Include the asynchronous reply handlers in FriendWork and CompanionChat. Only reads of these
// five fields are redirected. Local settings screens and writes keep the unmodified installation data.
@Mixin(value = FriendEntity.class, targets = {"net.donila.friend.entity.FriendWork",
        "net.donila.friend.talk.CompanionChat"}, remap = false)
abstract class HubBehavior {
    @Redirect(method = "*", at = @At(value = "FIELD", target = "Lnet/donila/friend/mind/Settings;hearingRange:D"))
    private double mcfriend$hearing(Settings local) {
        var choice = HubCloud.behavior();
        return choice != null && choice.hearingRange() != null ? choice.hearingRange() : local.hearingRange;
    }
}

@Mixin(targets = "net.donila.friend.entity.FriendWork", remap = false)
abstract class HubWorkOptions {
    @Redirect(method = "explain", at = @At(value = "FIELD", target = "Lnet/donila/friend/mind/Settings;explain:Z"))
    private boolean mcfriend$explain(Settings local) {
        var choice = HubCloud.behavior();
        return choice != null && choice.explain() != null ? choice.explain() : local.explain;
    }

    @Redirect(method = "reportPaths", at = @At(value = "FIELD", target = "Lnet/donila/friend/mind/Settings;showPaths:Z"))
    private boolean mcfriend$paths(Settings local) {
        var choice = HubCloud.behavior();
        return choice != null && choice.showPaths() != null ? choice.showPaths() : local.showPaths;
    }
}

@Mixin(value = WalkingState.class, remap = false)
abstract class HubWalking {
    @Redirect(method = "spreadAtAll", at = @At(value = "FIELD", target = "Lnet/donila/friend/mind/Settings;lay:Z"))
    private boolean mcfriend$lay(Settings local) {
        var choice = HubCloud.behavior();
        return choice != null && choice.lay() != null ? choice.lay() : local.lay;
    }
}

@Mixin(value = HitReactions.class, remap = false)
abstract class HubHitReactions {
    @Redirect(method = "enabled", at = @At(value = "FIELD", target = "Lnet/donila/friend/mind/Settings;reactToHits:Z"))
    private static boolean mcfriend$react(Settings local) {
        var choice = HubCloud.behavior();
        return choice != null && choice.reactToHits() != null ? choice.reactToHits() : local.reactToHits;
    }
}
