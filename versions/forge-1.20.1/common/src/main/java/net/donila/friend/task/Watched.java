package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Watched {
    public static final double FAR = 16.0;
    static final double HEAD_WIDTH = 0.6;
    public static final int CEILING = 140;
    public static final int AFTER_SPEECH = 40;
    private int piggyBank;
    private int silent = 40;
    private boolean look3;
    private boolean began;
    private Player who2;
    private Vec3 previousView;
    private Vec3 previousTarget;
    private boolean intentional;

    public void tick(BoryaEntity who) {
        Player player = who.level()
            .getNearestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, who2 -> EntitySelector.NO_SPECTATORS.test(who2) && who2.isAlive());
        if (this.who2 != player) {
            this.previousView = null;
            this.previousTarget = null;
            this.intentional = false;
            this.piggyBank = 0;
        }
        int was = this.piggyBank;
        this.silent = who.bubble().say() ? 0 : Math.min(40, this.silent + 1);
        this.who2 = player;
        Vec3 view = player == null ? null : player.getViewVector(1.0F);
        Vec3 target = player == null ? null : who.getEyePosition().subtract(player.getEyePosition());
        boolean looking = aimedAt(view, target) && Sights.saw22(player, who);
        if (!looking) {
            this.intentional = false;
        } else if (this.previousView != null
            && !aimedAt(this.previousView, this.previousTarget)
            && !aimedAt(this.previousView, target)) {
            // With today's target held fixed, the camera turn entered its cone.
            this.intentional = true;
        }
        this.previousView = view;
        this.previousTarget = target;
        this.look3 = looking && this.intentional;
        boolean saveUp = this.look3 && this.silent >= 40;
        this.piggyBank = saveUp ? Math.min(140, this.piggyBank + 1) : Math.max(0, this.piggyBank - 1);
        this.began = was == 0 && this.piggyBank > 0;
    }

    public boolean look3() {
        return this.look3;
    }

    public int piggyBank() {
        return this.piggyBank;
    }

    public boolean began() {
        return this.began;
    }

    public Player who2() {
        return this.who2;
    }

    static boolean lookOnPrep(Player player, BoryaEntity who) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        return aimedAt(player.getViewVector(1.0F), who.getEyePosition().subtract(player.getEyePosition())) && Sights.saw22(player, who);
    }

    private static boolean aimedAt(Vec3 view, Vec3 target) {
        if (view == null || target == null) {
            return false;
        }
        double distance = target.length();
        return distance >= 0.5 && distance <= 16.0
            && view.dot(target.scale(1.0 / distance)) >= Math.cos(Math.atan2(HEAD_WIDTH, distance));
    }
}
