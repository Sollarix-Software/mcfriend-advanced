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

    public void tick(BoryaEntity who) {
        PlayerEntity player = who.getEntityWorld().getClosestPlayer(who.getX(), who.getY(), who.getZ(), 16.0, who2 -> EntityPredicates.EXCEPT_SPECTATOR.test(who2) && who2.isAlive());
        int was = this.piggyBank;
        this.silent = who.bubble().say() ? 0 : Math.min(40, this.silent + 1);
        this.who2 = player;
        this.look3 = Watched.lookOnPrep(player, who);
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
        Vec3d thereTo = new Vec3d(who.getX(), who.getEyeY(), who.getZ()).subtract(new Vec3d(player.getX(), player.getEyeY(), player.getZ()));
        double far = thereTo.length();
        if (far < 0.5 || far > 16.0) {
            return false;
        }
        double cosine = player.getRotationVec(1.0f).dotProduct(thereTo.multiply(1.0 / far));
        double corner2 = Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, cosine))));
        if (corner2 > Math.toDegrees(Math.atan2(0.6, far))) {
            return false;
        }
        return Sights.saw22((Entity)player, (Entity)who);
    }
}

