package net.donila.friend.client;

import net.donila.friend.module.emotecraft.BoryaGesture;
import net.minecraft.world.entity.Pose;

public final class Model26Acceptance {
    private Model26Acceptance() {}

    public static void verify() {
        var model = new BoryaModel(BoryaModel.createBodyLayer().bakeRoot());
        var tail = model.body.getChild("tail_1");
        var tip = tail.getChild("tail_2").getChild("tail_3");
        var state = new WalkerRenderState();
        state.pose = Pose.STANDING;
        state.ageInTicks = 10;
        model.setupAnim(state);
        float idle = tail.xRot;
        state.gesture = BoryaGesture.WAVE;
        model.setupAnim(state);
        if (model.rightArm.xRot > -2 || model.rightSleeve.xRot != model.rightArm.xRot) {
            throw new AssertionError("wave and sleeve");
        }
        state.pose = Pose.SLEEPING;
        state.tailBlend = 1;
        model.setupAnim(state);
        if (model.rightArm.xRot != 0 || model.rightLeg.xRot != 0 || Math.abs(tail.xRot - idle) < 1
                || !Float.isFinite(tip.xRot)) throw new AssertionError("sleeping pose");
        state.pose = Pose.STANDING;
        state.tailBlend = 0;
        state.gesture = null;
        model.setupAnim(state);
        if (Math.abs(tail.xRot - idle) > 0.001f || model.rightArm.xRot < -2) throw new AssertionError("pose reset");
        System.out.println("CI_MODEL_26_OK");
    }
}
