package net.donila.friend.task;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.talk.Lines;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import java.util.Random;

public abstract class WaterWorld {
    Vec3d onPrepWater;
    PlayerEntity pushed;
    PlayerEntity you;

    abstract void startShore(BoryaEntity who, Lines.Phrase phrase, String how, boolean present);
    abstract void describe(BoryaEntity who, Lines.Phrase phrase, String event, String reason, long now);

    public void sayOnPrepShore(BoryaEntity who, Lines.Phrase phrase, PlayerEntity player, String how) {
        if (phrase == null || phrase.empty()) return;
        if (player != null) this.you = player;
        startShore(who, phrase, how, player != null);
    }

    void say2(BoryaEntity who, Lines.Phrase phrase, Identifier kind, String event, String reason, long now) {
        who.bubble().say2(phrase, this);
        who.met().met(kind);
        describe(who, phrase, event, reason, now);
    }

    static double depth(BoryaEntity who) { return who.getFluidHeight(FluidTags.WATER); }

    static double drop(BoryaEntity who, double height) {
        Vec3d where = dripped3(who, height);
        ((ServerWorld)who.getEntityWorld()).spawnParticles(ParticleTypes.FALLING_WATER, where.x, where.y, where.z, 1, 0.0, 0.0, 0.0, 0.0);
        return where.y - Math.min(who.prevY, who.getY());
    }

    public PlayerEntity whomDat() {
        return this.you;
    }

    static Vec3d dripped3(BoryaEntity who, double howFar) {
        double z;
        double x;
        double inDeeper;
        double aside;
        Random lot = who.getEntityWorld().random;
        double share2 = (who.isInSneakingPose() ? 1.75 : 2.0) / 2.0;
        double y = lot.nextDouble() * Math.min(1.9 * share2, howFar * share2);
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
        double edge = lot.nextDouble() * 2.0 * ((aside += 0.03) + (inDeeper += 0.03));
        if (edge < 2.0 * aside) {
            x = edge - aside;
            z = lot.nextBoolean() ? inDeeper : -inDeeper;
        } else {
            z = edge - 2.0 * aside - inDeeper;
            x = lot.nextBoolean() ? aside : -aside;
        }
        double turns = Math.toRadians(who.bodyYaw);
        double forwardX = -Math.sin(turns);
        double forwardZ = Math.cos(turns);
        double rightX = -Math.cos(turns);
        double rightZ = -Math.sin(turns);
        return new Vec3d(who.prevX + rightX * x + forwardX * z, Math.min(who.prevY, who.getY()) + y, who.prevZ + rightZ * x + forwardZ * z);
    }
}
