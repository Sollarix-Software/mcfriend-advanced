package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.world.BlockView;

public final class Listens extends ListeningTask {
    static final class Target {
        MobEntity mob;
        PlayerEntity you;
        Vec3d sound;
        Vec3d youWhere;
        BlockPos place;

        BlockPos find(BoryaEntity who, boolean notAfraid) {
            Vec3d tr = this.you.getPos();
            Vec3d towardSound = this.sound.subtract(tr).multiply(1.0, 0.0, 1.0);
            if (towardSound.length() < 0.001) {
                towardSound = who.getPos().subtract(tr).multiply(1.0, 0.0, 1.0);
            }
            if (towardSound.length() < 0.001) {
                return null;
            }
            Vec3d point = tr.add(towardSound.normalize().multiply(notAfraid ? 1.5 : -1.2));
            BlockPos ts = new BlockPos(point);
            BlockPos best = null;
            double nearest = Double.MAX_VALUE;
            for (int dx = -1; dx <= 1; ++dx) {
                for (int dy = -1; dy <= 1; ++dy) {
                    for (int dz = -1; dz <= 1; ++dz) {
                        double far;
                        BlockPos toward = ts.add(dx, dy, dz);
                        if (toward.equals(this.you.getBlockPos()) || !Terrain.standable((BlockView)who.getEntityWorld(), toward, who.getHeight()) || !((far = Vec3d.ofBottomCenter((Vec3i)toward).squaredDistanceTo(point)) < nearest)) continue;
                        nearest = far;
                        best = toward;
                    }
                }
            }
            return best;
        }
    }
}
