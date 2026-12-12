package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Items;

@ClientOnly
final class BoryaModel extends PlayerModel<WalkerEntity> {
    private static final float HAND_AHEAD = -0.8F;

    BoryaModel(ModelPart root) {
        super(root, true);
    }

    public void prepareMobModel(WalkerEntity who, float step2, float span, float share2) {
        this.rightArmPose = who.isUsingItem() && who.getUseItem().is(Items.BOW) ? ArmPose.BOW_AND_ARROW : ArmPose.EMPTY;
        this.leftArmPose = who.isUsingItem() && who.getUsedItemHand() == InteractionHand.OFF_HAND && who.getUseItem().is(Items.SHIELD) ? ArmPose.BLOCK : ArmPose.EMPTY;
        super.prepareMobModel(who, step2, span, share2);
    }

    public void setupAnim(WalkerEntity who, float step2, float span, float time, float head, float tilt) {
        super.setupAnim(who, step2, span, time, head, tilt);
        if (who.hasPose(Pose.SLEEPING)) {
            for (ModelPart parts2 : List.of(this.rightArm, this.leftArm, this.rightLeg, this.leftLeg)) {
                parts2.xRot = 0.0F;
                parts2.yRot = 0.0F;
                parts2.zRot = 0.0F;
            }

            this.rightSleeve.copyFrom(this.rightArm);
            this.leftSleeve.copyFrom(this.leftArm);
            this.rightPants.copyFrom(this.rightLeg);
            this.leftPants.copyFrom(this.leftLeg);
        } else {
            boolean show3 = who instanceof BoryaEntity borya && borya.show3();
            if (show3
                || who.getOffhandItem().is(ItemTags.FLOWERS)
                || who.getOffhandItem().is(ItemTags.FISHES)
                || who.getOffhandItem().is(ItemTags.SWORDS)
                || who.getOffhandItem().is(ItemTags.AXES)) {
                this.leftArm.xRot = -0.8F;
                this.leftArm.yRot = 0.0F;
                this.leftArm.zRot = 0.0F;
                this.leftSleeve.copyFrom(this.leftArm);
            }
        }
    }
}
