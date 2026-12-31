package net.donila.friend.client;

import net.donila.friend.module.emotecraft.BoryaGesture;
import net.donila.friend.entity.EarStyle;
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
        var ear = model.head.getChild("left_ear_6");
        if (ear.visible) throw new AssertionError("legacy skin gained ears");
        state.earStyle = 6;
        model.setupAnim(state);
        if (!ear.visible || model.hat.visible) throw new AssertionError("tufted ears");
        float up = ear.xRot;
        state.earExpression = EarStyle.FEAR;
        model.setupAnim(state);
        if (Math.abs(ear.xRot - up) < .3F) throw new AssertionError("ear reaction");
        state.earStyle = 0;
        model.setupAnim(state);
        if (ear.visible || !model.hat.visible) throw new AssertionError("ear visibility reset");
        state.gesture = BoryaGesture.WAVE;
        model.setupAnim(state);
        if (model.rightArm.xRot > -2 || model.rightSleeve.xRot != model.rightArm.xRot) {
            throw new AssertionError("wave and sleeve");
        }
        state.pose = Pose.SLEEPING;
        state.ageInTicks = 9;
        state.tailBlend = 1;
        state.earExpression = EarStyle.SLEEP;
        model.setupAnim(state);
        float restArm = model.leftArm.xRot;
        float restTail = tip.zRot;
        if (restArm >= 0 || model.rightLeg.xRot >= 0 || Math.abs(tail.xRot - idle) < 1
                || !Float.isFinite(tip.xRot)) throw new AssertionError("sleeping pose");
        state.earExpression = EarStyle.NIGHTMARE;
        model.setupAnim(state);
        if (ear.visible || Math.abs(model.leftArm.xRot - restArm) < .15F || Math.abs(tip.zRot - restTail) < .01F
                || model.leftSleeve.xRot != model.leftArm.xRot || model.rightPants.xRot != model.rightLeg.xRot)
            throw new AssertionError("sleep reaction with ears hidden");
        state.pose = Pose.STANDING;
        state.ageInTicks = 10;
        state.earExpression = EarStyle.IDLE;
        state.tailBlend = 0;
        state.gesture = null;
        model.setupAnim(state);
        if (Math.abs(tail.xRot - idle) > 0.001f || model.rightArm.xRot < -2) throw new AssertionError("pose reset");
        System.out.println("CI_MODEL_26_OK");
    }
}
