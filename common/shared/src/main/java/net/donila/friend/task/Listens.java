package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.move.Terrain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Listens extends ListeningTask {
    static final class Target {
        Mob mob;
        Player you;
        Vec3 sound;
        Vec3 youWhere;
        BlockPos place;

        BlockPos find(BoryaEntity who, boolean notAfraid) {
            Vec3 tr = this.you.position();
            Vec3 towardSound = this.sound.subtract(tr).multiply(1.0, 0.0, 1.0);
            if (towardSound.length() < 0.001) {
                towardSound = who.position().subtract(tr).multiply(1.0, 0.0, 1.0);
            }

            if (towardSound.length() < 0.001) {
                return null;
            }

            Vec3 point = tr.add(towardSound.normalize().scale(notAfraid ? 1.5 : -1.2));
            BlockPos ts = BlockPos.containing(point);
            BlockPos best = null;
            double nearest = Double.MAX_VALUE;

            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos toward = ts.offset(dx, dy, dz);
                        if (!toward.equals(this.you.blockPosition()) && Terrain.standable(who.level(), toward, who.getBbHeight())) {
                            double far = Vec3.atBottomCenterOf(toward).distanceToSqr(point);
                            if (far < nearest) {
                                nearest = far;
                                best = toward;
                            }
                        }
                    }
                }
            }

            return best;
        }
    }
}
