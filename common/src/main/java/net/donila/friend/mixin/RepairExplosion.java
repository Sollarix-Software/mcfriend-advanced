package net.donila.friend.mixin;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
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
    @Unique private Map<BlockPos, BlockState> mcfriend$before;
    @Unique private List<BoryaEntity> mcfriend$builders;

    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void mcfriend$capture(boolean particles, CallbackInfo info) {
        if (!(level instanceof ServerLevel)) return;
        for (BlockPos pos : ((Explosion) (Object) this).getToBlow()) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            if (mcfriend$builders == null) {
                mcfriend$builders = level.getEntitiesOfClass(BoryaEntity.class, new AABB(pos).inflate(96));
                if (mcfriend$builders.isEmpty()) {
                    mcfriend$builders = null;
                    return;
                }
            }
            boolean relevant = false;
            for (BoryaEntity who : mcfriend$builders) {
                var home = who.home().home();
                if (home != null && HomeRepair.inRepairZone(home, pos)) {
                    relevant = true;
                    break;
                }
            }
            if (!relevant) continue;
            if (mcfriend$before == null) mcfriend$before = new LinkedHashMap<>();
            mcfriend$before.put(pos.immutable(), state);
        }
    }

    @Inject(method = "finalizeExplosion", at = @At("RETURN"))
    private void mcfriend$damage(boolean particles, CallbackInfo info) {
        if (mcfriend$builders == null) return;
        for (BoryaEntity who : mcfriend$builders) {
            if (mcfriend$before == null || !who.isAlive()) continue;
            who.homeRepair().recordBlast(who, (ServerLevel) level, mcfriend$before);
        }
        mcfriend$before = null;
        mcfriend$builders = null;
    }
}
