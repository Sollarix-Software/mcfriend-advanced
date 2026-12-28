package net.donila.friend.mixin;

import net.donila.friend.entity.BlastLog;
import net.donila.friend.task.HomeRepair;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Explosion.class)
public abstract class RepairExplosion {
    @Shadow @Final private World world;
    @Unique private BlastLog<BlockPos, BlockState> mcfriend$blast;

    @Inject(method = "affectWorld", at = @At("HEAD"))
    private void mcfriend$capture(boolean particles, CallbackInfo info) {
        if (!(world instanceof ServerWorld)) return;
        mcfriend$blast = new BlastLog<>();
        mcfriend$blast.capture(((Explosion) (Object) this).getAffectedBlocks(), world::getBlockState, BlockState::isAir,
            pos -> world.getEntitiesByClass(BoryaEntity.class, new Box(pos).expand(BlastLog.SEARCH_RADIUS), who -> true),
            HomeRepair::inRepairZone, BlockPos::toImmutable);
    }

    @Inject(method = "affectWorld", at = @At("RETURN"))
    private void mcfriend$damage(boolean particles, CallbackInfo info) {
        if (mcfriend$blast == null) return;
        mcfriend$blast.record((who, before) -> who.homeRepair().recordBlast(who, (ServerWorld) world, before));
        mcfriend$blast = null;
    }
}
