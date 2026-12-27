package net.donila.friend.mixin;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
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
    @Unique private Map<BlockPos, BlockState> mcfriend$before;
    @Unique private List<BoryaEntity> mcfriend$builders;

    @Inject(method = "affectWorld", at = @At("HEAD"))
    private void mcfriend$capture(boolean particles, CallbackInfo info) {
        if (!(world instanceof ServerWorld)) return;
        for (BlockPos pos : ((Explosion) (Object) this).getAffectedBlocks()) {
            BlockState state = world.getBlockState(pos);
            if (state.isAir()) continue;
            if (mcfriend$builders == null) {
                mcfriend$builders = world.getEntitiesByClass(BoryaEntity.class, new Box(pos).expand(96), who -> true);
                if (mcfriend$builders.isEmpty()) {
                    mcfriend$builders = null;
                    return;
                }
            }
            boolean relevant = false;
            for (BoryaEntity who : mcfriend$builders) {
                net.donila.friend.home.HomeMemory.Home home = who.home().home();
                if (home != null && HomeRepair.inRepairZone(home, pos)) {
                    relevant = true;
                    break;
                }
            }
            if (!relevant) continue;
            if (mcfriend$before == null) mcfriend$before = new LinkedHashMap<>();
            mcfriend$before.put(pos.toImmutable(), state);
        }
    }

    @Inject(method = "affectWorld", at = @At("RETURN"))
    private void mcfriend$damage(boolean particles, CallbackInfo info) {
        if (mcfriend$builders == null) return;
        for (BoryaEntity who : mcfriend$builders) {
            if (mcfriend$before == null || !who.isAlive()) continue;
            who.homeRepair().recordBlast(who, (ServerWorld) world, mcfriend$before);
        }
        mcfriend$before = null;
        mcfriend$builders = null;
    }
}
