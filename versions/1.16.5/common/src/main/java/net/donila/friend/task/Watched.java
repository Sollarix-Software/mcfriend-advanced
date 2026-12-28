package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.math.Vec3d;

public final class Watched extends GazeResponse {
    static final class Frame {
        PlayerEntity player, who2, respondent;
        Vec3d previousView, previousTarget, view, target;

        void findPlayer(BoryaEntity who) {
            player = who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), FAR, who2 -> EntityPredicates.EXCEPT_SPECTATOR.test(who2) && who2.isAlive());
        }

        void sample(BoryaEntity who) {
            view = player == null ? null : player.getRotationVec(1.0F);
            target = player == null ? null : new Vec3d(who.getX(), who.getEyeY(), who.getZ()).subtract(new Vec3d(player.getX(), player.getEyeY(), player.getZ()));
        }

        double alignment() { return view.dotProduct(target.normalize()); }
        float yaw() { return player.yaw; }
        float pitch() { return player.pitch; }
    }

    public PlayerEntity who2() {
        return frame.who2;
    }

    static boolean lookOnPrep(PlayerEntity player, BoryaEntity who) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        return aimedAt(player.getRotationVec(1.0F), new Vec3d(who.getX(), who.getEyeY(), who.getZ()).subtract(new Vec3d(player.getX(), player.getEyeY(), player.getZ()))) && Sights.saw22((Entity)player, (Entity)who);
    }

    static boolean aimedAt(Vec3d view, Vec3d target) {
        if (view == null || target == null) {
            return false;
        }
        return insideView(target.length(), view.dotProduct(target));
    }
}
