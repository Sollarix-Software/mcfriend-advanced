/*
 * Decompiled with CFR 0.152.
 * Ported to 1.16.5 (yarn 1.16.5+build.10).
 */
package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.EntityPose;
import net.minecraft.item.AxeItem;
import net.minecraft.item.Items;
import net.minecraft.item.SwordItem;
import net.minecraft.tag.ItemTags;
import net.minecraft.util.Hand;

@ClientOnly
final class BoryaModel
extends PlayerEntityModel<WalkerEntity> {
    private static final float HAND_AHEAD = -0.8f;

    BoryaModel(float gap) {
        super(gap, true);
    }

    @Override
    public void animateModel(WalkerEntity who, float step2, float span, float share2) {
        this.rightArmPose = who.isUsingItem() && who.getActiveItem().getItem() == Items.BOW ? BipedEntityModel.ArmPose.BOW_AND_ARROW : BipedEntityModel.ArmPose.EMPTY;
        this.leftArmPose = who.isUsingItem() && who.getActiveHand() == Hand.OFF_HAND && who.getActiveItem().getItem() == Items.SHIELD ? BipedEntityModel.ArmPose.BLOCK : BipedEntityModel.ArmPose.EMPTY;
        super.animateModel(who, step2, span, share2);
    }

    @Override
    public void setAngles(WalkerEntity who, float step2, float span, float time, float head, float tilt) {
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
            return;
        }
        boolean bl = show3 = who instanceof BoryaEntity && (borya = (BoryaEntity)who).show3();
        if (show3 || who.getOffHandStack().getItem().isIn(ItemTags.FLOWERS) || who.getOffHandStack().getItem().isIn(ItemTags.FISHES) || who.getOffHandStack().getItem() instanceof SwordItem || who.getOffHandStack().getItem() instanceof AxeItem) {
            this.leftArm.pitch = -0.8f;
            this.leftArm.yaw = 0.0f;
            this.leftArm.roll = 0.0f;
            this.leftSleeve.copyTransform(this.leftArm);
        }
    }
}