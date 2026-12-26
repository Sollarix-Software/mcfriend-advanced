package net.donila.friend.mixin;

import net.donila.friend.skills.BoryaProgress;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.TimeCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** /time add явно проматывает время: Боря его прожил, в отличие от перевода часов /time set. */
@Mixin(TimeCommand.class)
public abstract class TimeAddLived {
    @Inject(method = "addTime", at = @At("HEAD"))
    private static void mcfriend$timeAdded(CommandSourceStack source, int time, CallbackInfoReturnable<Integer> cir) {
        if (!net.donila.friend.entity.Companions.personal(source.getServer())) {
            BoryaProgress.timeAdded(time);
            return;
        }
        for (var level : source.getServer().getAllLevels()) {
            for (var borya : level.getEntities(net.donila.friend.entity.ModEntities.BORYA, entity -> entity.ownerId().isPresent())) {
                try (var scope = net.donila.friend.skills.WorldSkills.activate(borya)) {
                    BoryaProgress.timeAdded(time);
                }
            }
        }
    }
}
