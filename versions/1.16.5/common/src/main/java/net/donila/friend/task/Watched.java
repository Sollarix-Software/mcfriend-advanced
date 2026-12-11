/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.task.Sights;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.predicate.entity.EntityPredicates;
import net.minecraft.util.math.Vec3d;

public final class Watched {
    public static final double FAR = 16.0;
    static final double HEAD_WIDTH = 0.6;
    public static final int CEILING = 140;
    public static final int AFTER_SPEECH = 40;
    private int piggyBank;
    private int silent = 40;
    private boolean look3;
    private boolean began;
    private PlayerEntity who2;
    private Vec3d previousView;
    private Vec3d previousTarget;
    private boolean intentional;

    public void tick(BoryaEntity who) {
        PlayerEntity player = who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, who2 -> EntityPredicates.EXCEPT_SPECTATOR.test(who2) && who2.isAlive());
        if (this.who2 != player) {
            this.previousView = null;
            this.previousTarget = null;
            this.intentional = false;
            this.piggyBank = 0;
        }
        int was = this.piggyBank;
        this.silent = who.bubble().say() ? 0 : Math.min(40, this.silent + 1);
        this.who2 = player;
        Vec3d view = player == null ? null : player.getRotationVec(1.0F);
        Vec3d target = player == null ? null : new Vec3d(who.getX(), who.getEyeY(), who.getZ()).subtract(new Vec3d(player.getX(), player.getEyeY(), player.getZ()));
        boolean looking = aimedAt(view, target) && Sights.saw22((Entity)player, (Entity)who);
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

    public PlayerEntity who2() {
        return this.who2;
    }

    static boolean lookOnPrep(PlayerEntity player, BoryaEntity who) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        return aimedAt(player.getRotationVec(1.0F), new Vec3d(who.getX(), who.getEyeY(), who.getZ()).subtract(new Vec3d(player.getX(), player.getEyeY(), player.getZ()))) && Sights.saw22((Entity)player, (Entity)who);
    }

    private static boolean aimedAt(Vec3d view, Vec3d target) {
        if (view == null || target == null) {
            return false;
        }
        double distance = target.length();
        return distance >= 0.5 && distance <= 16.0
            && view.dotProduct(target.multiply(1.0 / distance)) >= Math.cos(Math.atan2(HEAD_WIDTH, distance));
    }
}
