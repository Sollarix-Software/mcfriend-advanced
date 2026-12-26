package net.donila.friend.mixin;

import java.util.LinkedHashMap;
import java.util.Map;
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

    @Inject(method = "finalizeExplosion", at = @At("HEAD"))
    private void mcfriend$capture(boolean particles, CallbackInfo info) {
        if (!(level instanceof ServerLevel)) return;
        for (BlockPos pos : ((Explosion) (Object) this).getToBlow()) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            if (mcfriend$before == null) mcfriend$before = new LinkedHashMap<>();
            mcfriend$before.put(pos.immutable(), state);
        }
    }

    @Inject(method = "finalizeExplosion", at = @At("RETURN"))
    private void mcfriend$damage(boolean particles, CallbackInfo info) {
        if (mcfriend$before == null) return;
        BlockPos first = mcfriend$before.keySet().iterator().next();
        for (BoryaEntity who : level.getEntitiesOfClass(BoryaEntity.class, new AABB(first).inflate(96))) {
            who.homeRepair().recordBlast(who, (ServerLevel) level, mcfriend$before);
        }
        mcfriend$before = null;
    }
}
