package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Watched extends GazeResponse {
    static final class Frame {
        Player player, who2, respondent;
        Vec3 previousView, previousTarget, view, target;

        void findPlayer(BoryaEntity who) {
            player = who.level()
            .getNearestPlayer(who.getX(), who.getY(), who.getZ(), FAR, who2 -> EntitySelector.NO_SPECTATORS.test(who2) && who2.isAlive());
        }

        void sample(BoryaEntity who) {
            view = player == null ? null : player.getViewVector(1.0F);
            target = player == null ? null : who.getEyePosition().subtract(player.getEyePosition());
        }

        double alignment() { return view.dot(target.normalize()); }
        float yaw() { return player.getYRot(); }
        float pitch() { return player.getXRot(); }
    }

    public Player who2() {
        return frame.who2;
    }

    static boolean lookOnPrep(Player player, BoryaEntity who) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        return aimedAt(player.getViewVector(1.0F), who.getEyePosition().subtract(player.getEyePosition())) && Sights.saw22(player, who);
    }

    static boolean aimedAt(Vec3 view, Vec3 target) {
        if (view == null || target == null) {
            return false;
        }
        return insideView(target.length(), view.dot(target));
    }
}
