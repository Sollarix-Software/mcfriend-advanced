/*
 * Decompiled with CFR 0.152.
 * Ported to 1.16.5 (yarn 1.16.5+build.10).
 */
package net.donila.friend.client;

import net.donila.friend.entity.CompanionLooks;

import net.donila.friend.platform.ClientOnly;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.module.emotecraft.BoryaGesture;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.EntityPose;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;

@ClientOnly
final class BoryaModel
extends PlayerEntityModel<WalkerEntity> {
    private int coat = -1;

    @Override
    public void render(net.minecraft.client.util.math.MatrixStack pose, net.minecraft.client.render.VertexConsumer vertices,
            int light, int overlay, float red, float green, float blue, float alpha) {
        if (coat >= 0 && coat < 16) {
            float[] color = net.minecraft.util.DyeColor.byId(coat).getColorComponents();
            red *= CompanionLooks.tint(color[0]);
            green *= CompanionLooks.tint(color[1]);
            blue *= CompanionLooks.tint(color[2]);
        }
        super.render(pose, vertices, light, overlay, red, green, blue, alpha);
    }

    private static final float HAND_AHEAD = -0.8f;
    /** 2π/40 — период idle 2 секунды. */
    /** 2π/80 — дыхание во сне, период 4 секунды. */

    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    /** Сглаженный вес позы «хвост прижат» на этот кадр. */
    private float tuck;

    BoryaModel(float gap) {
        super(gap, true);
        // В yarn 1.16.5 тело называется body (torso — имя более новых версий).
        this.textureWidth = 64;
        this.textureHeight = 64;
        this.tail1 = tailBone(56, 16, 0.0f, 10.0f, 2.0f, 5.0f, BodyMotion.REST_1);
        this.tail2 = tailBone(56, 23, 0.0f, 5.0f, 0.0f, 5.0f, BodyMotion.REST_2);
        this.tail3 = tailBone(56, 30, 0.0f, 5.0f, 0.0f, 4.0f, BodyMotion.REST_3);
        ModelPart tip = new ModelPart(this, 56, 36);
        tip.addCuboid(-1.0f, 4.0f, -1.0f, 2.0f, 2.0f, 2.0f);
        this.tail3.addChild(tip);
        this.tail2.addChild(this.tail3);
        this.tail1.addChild(this.tail2);
        this.body.addChild(this.tail1);
    }

    private ModelPart tailBone(int u, int v, float pivotX, float pivotY, float pivotZ, float length, float restPitch) {
        ModelPart bone = new ModelPart(this, u, v);
        bone.setPivot(pivotX, pivotY, pivotZ);
        bone.addCuboid(-1.0f, 0.0f, -1.0f, 2.0f, length, 2.0f);
        bone.pitch = restPitch;
        return bone;
    }

    @Override
    public void animateModel(WalkerEntity who, float step2, float span, float share2) {
        this.rightArmPose = who.isUsingItem() && who.getActiveItem().getItem() == Items.BOW ? BipedEntityModel.ArmPose.BOW_AND_ARROW : BipedEntityModel.ArmPose.EMPTY;
        this.leftArmPose = who.isUsingItem() && who.getActiveHand() == Hand.OFF_HAND && who.getActiveItem().getItem() == Items.SHIELD ? BipedEntityModel.ArmPose.BLOCK : BipedEntityModel.ArmPose.EMPTY;
        super.animateModel(who, step2, span, share2);
        float linear = MathHelper.lerp(share2, who.prevTailTuck(), who.tailTuck());
        this.tuck = linear * linear * (3.0f - 2.0f * linear);
    }

    @Override
    public void setAngles(WalkerEntity who, float step2, float span, float time, float head, float tilt) {
        this.coat = who instanceof net.donila.friend.entity.BoryaEntity
            ? ((net.donila.friend.entity.BoryaEntity)who).coat() : -1;
        BoryaEntity borya;
        boolean show3;
        super.setAngles(who, step2, span, time, head, tilt);
        if (who.getPose() == EntityPose.SLEEPING) {
            for (ModelPart parts2 : List.of(this.rightArm, this.leftArm, this.rightLeg, this.leftLeg)) {
                parts2.pitch = 0.0f;
                parts2.yaw = 0.0f;
                parts2.roll = 0.0f;
            }
            this.rightSleeve.copyTransform(this.rightArm);
            this.leftSleeve.copyTransform(this.leftArm);
            this.rightPants.copyTransform(this.rightLeg);
            this.leftPants.copyTransform(this.leftLeg);
        } else {
            boolean bl = show3 = who instanceof BoryaEntity && (borya = (BoryaEntity)who).show3();
            if (show3 || who.getOffHandStack().getItem().isIn(ItemTags.FLOWERS) || who.getOffHandStack().getItem().isIn(ItemTags.FISHES) || who.getOffHandStack().getItem() instanceof SwordItem || who.getOffHandStack().getItem() instanceof AxeItem) {
                this.leftArm.pitch = HAND_AHEAD;
                this.leftArm.yaw = 0.0f;
                this.leftArm.roll = 0.0f;
                this.leftSleeve.copyTransform(this.leftArm);
            }
        }
        if (who instanceof BoryaEntity && !who.isSleeping() && !who.isUsingItem()
                && !who.isTouchingWater() && !who.hasVehicle()) {
            this.animateGesture((BoryaEntity) who, time);
        }
        this.poseTail(who, step2, span, time);
    }

    private final BodyMotion motion = new BodyMotion();

    static float sin(float angle) {
        return MathHelper.sin(angle);
    }

    private void animateGesture(BoryaEntity borya, float time) {
        BoryaGesture gesture = borya.currentGesture();
        if (gesture == null) return;
        motion.gesture(gesture, time - borya.gestureStartedAt(), rightArm.pitch, rightArm.roll,
            leftArm.pitch, leftArm.roll, rightLeg.pitch, leftLeg.pitch);
        rightArm.pitch = motion.rightArmX;
        rightArm.roll = motion.rightArmZ;
        leftArm.pitch = motion.leftArmX;
        leftArm.roll = motion.leftArmZ;
        rightLeg.pitch = motion.rightLegX;
        leftLeg.pitch = motion.leftLegX;
        this.rightSleeve.copyTransform(this.rightArm);
        this.leftSleeve.copyTransform(this.leftArm);
        this.rightPants.copyTransform(this.rightLeg);
        this.leftPants.copyTransform(this.leftLeg);
    }

    /**
     * Качание idle/walk, затем смешение с позой «прижат» (сон и плавание).
     * Амплитуды в градусах, фазы синуса — в радианах, как в tail.bbmodel.
     */
    private void poseTail(WalkerEntity who, float step, float span, float time) {
        motion.tail(step, span, time, this.tuck, who.getPose() == EntityPose.SLEEPING, true);
        applyTail();
    }

    void preview(float time, float yaw, float pitch) {
        head.yaw = yaw;
        head.pitch = pitch;
        hat.copyTransform(head);
        motion.tail(0, 0, time, 0, false, true);
        applyTail();
    }

    private void applyTail() {
        tail1.pitch = motion.tail1X;
        tail1.yaw = motion.tail1Y;
        tail1.roll = 0;
        tail2.pitch = motion.tail2X;
        tail2.yaw = 0;
        tail2.roll = motion.tail2Z;
        tail3.pitch = motion.tail3X;
        tail3.yaw = 0;
        tail3.roll = motion.tail3Z;
    }

}
