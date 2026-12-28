package net.donila.friend.mixin;

import net.donila.friend.entity.BlastLog;
import net.donila.friend.task.HomeRepair;
import net.donila.friend.entity.BoryaEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.Explosion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Explosion.class)
public abstract class RepairExplosion {
    @Shadow @Final private Level level;
    @Unique private BlastLog<BlockPos, BlockState> mcfriend$blast;

    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void mcfriend$capture(boolean particles, CallbackInfo info) {
        if (!(level instanceof ServerLevel)) return;
        mcfriend$blast = new BlastLog<>();
        mcfriend$blast.capture(((Explosion) (Object) this).getToBlow(), level::getBlockState, BlockState::isAir,
            pos -> level.getEntitiesOfClass(BoryaEntity.class, new AABB(pos).inflate(BlastLog.SEARCH_RADIUS)),
            HomeRepair::inRepairZone, BlockPos::immutable);
    }

    @Inject(method = "finalizeExplosion", at = @At("RETURN"))
    private void mcfriend$damage(boolean particles, CallbackInfo info) {
        if (mcfriend$blast == null) return;
        mcfriend$blast.record((who, before) -> who.homeRepair().recordBlast(who, (ServerLevel) level, before));
        mcfriend$blast = null;
    }
}
