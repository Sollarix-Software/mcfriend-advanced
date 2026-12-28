package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public abstract class WaterWorld {
    Vec3 onPrepWater;
    Player pushed;
    Player you;

    abstract void startShore(BoryaEntity who, Lines.Phrase phrase, String how, boolean present);
    abstract void describe(BoryaEntity who, Lines.Phrase phrase, String event, String reason, long now);

    public void sayOnPrepShore(BoryaEntity who, Lines.Phrase phrase, Player player, String how) {
        if (phrase == null || phrase.empty()) return;
        if (player != null) this.you = player;
        startShore(who, phrase, how, player != null);
    }

    void say2(BoryaEntity who, Lines.Phrase phrase, ResourceLocation kind, String event, String reason, long now) {
        who.bubble().say2(phrase, this);
        who.met().met(kind);
        describe(who, phrase, event, reason, now);
    }

    static double depth(BoryaEntity who) { return who.getFluidHeight(FluidTags.WATER); }

    static double drop(BoryaEntity who, double height) {
        Vec3 where = dripped3(who, height);
        ((ServerLevel)who.level()).sendParticles(ParticleTypes.FALLING_WATER, where.x, where.y, where.z, 1, 0.0, 0.0, 0.0, 0.0);
        return where.y - Math.min(who.yo, who.getY());
    }

    public Player whomDat() {
        return this.you;
    }

    static Vec3 dripped3(BoryaEntity who, double howFar) {
        RandomSource lot = who.getRandom();
        double share2 = (who.isCrouching() ? 1.75 : 2.0) / 2.0;
        double y = lot.nextDouble() * Math.min(1.9 * share2, howFar * share2);
        double aside;
        double inDeeper;
        if (y < 0.75 * share2) {
            aside = 0.25;
            inDeeper = 0.125;
        } else if (y < 1.5 * share2) {
            aside = 0.4375;
            inDeeper = 0.125;
        } else {
            aside = 0.25;
            inDeeper = 0.25;
        }

        aside += 0.03;
        inDeeper += 0.03;
        double edge = lot.nextDouble() * 2.0 * (aside + inDeeper);
        double x;
        double z;
        if (edge < 2.0 * aside) {
            x = edge - aside;
            z = lot.nextBoolean() ? inDeeper : -inDeeper;
        } else {
            z = edge - 2.0 * aside - inDeeper;
            x = lot.nextBoolean() ? aside : -aside;
        }

        double turns = Math.toRadians(who.yBodyRot);
        double forwardX = -Math.sin(turns);
        double forwardZ = Math.cos(turns);
        double rightX = -Math.cos(turns);
        double rightZ = -Math.sin(turns);
        return new Vec3(who.xo + rightX * x + forwardX * z, Math.min(who.yo, who.getY()) + y, who.zo + rightZ * x + forwardZ * z);
    }
}
