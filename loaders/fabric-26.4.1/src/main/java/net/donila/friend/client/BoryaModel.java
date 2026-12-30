package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.module.emotecraft.BoryaGesture;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.Identifier;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;

/**
 * Тонкая модель игрока и хвост из трёх костей, потомок {@code body}.
 * Сечение 2×2, длина с кончиком ровно 1 блок. Полоса UV x56…63, y16…47 той же текстуры 64×64.
 */
@ClientOnly
public final class BoryaModel extends PlayerModel {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
        Identifier.fromNamespaceAndPath("mcfriend", "borya"), "main");

    public static void registerLayer() {
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(LAYER, BoryaModel::createBodyLayer);
    }

    /** Покой: назад и чуть вверх, затем загиб. Углы в радианах. */
    /** Сон и плавание: хвост вдоль ног, кончик чуть внутрь. */

    private final EarParts ears;
    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    /** Сглаженный вес прижатия на этот кадр, 0…1. */
    BoryaModel(ModelPart root) {
        super(root, WalkerAppearance.SLIM);
        this.ears = new EarParts(this.head);
        this.tail1 = this.body.getChild("tail_1");
        this.tail2 = this.tail1.getChild("tail_2");
        this.tail3 = this.tail2.getChild("tail_3");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, WalkerAppearance.SLIM);
        EarParts.attach(mesh.getRoot().getChild("head"));
        PartDefinition body = mesh.getRoot().getChild("body");
        PartDefinition tail1 = body.addOrReplaceChild(
            "tail_1",
            CubeListBuilder.create().texOffs(56, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F),
            PartPose.offsetAndRotation(0.0F, 10.0F, 2.0F, BodyMotion.REST_1, 0.0F, 0.0F)
        );
        PartDefinition tail2 = tail1.addOrReplaceChild(
            "tail_2",
            CubeListBuilder.create().texOffs(56, 23).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 5.0F, 2.0F),
            PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, BodyMotion.REST_2, 0.0F, 0.0F)
        );
        tail2.addOrReplaceChild(
            "tail_3",
            CubeListBuilder.create()
                .texOffs(56, 30)
                .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F)
                .texOffs(56, 36)
                .addBox(-1.0F, 4.0F, -1.0F, 2.0F, 2.0F, 2.0F),
            PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, BodyMotion.REST_3, 0.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(AvatarRenderState state) {
        super.setupAnim(state);
        if (!(state instanceof WalkerRenderState who)) return;
        float time = state.ageInTicks;
        this.hat.visible = !ears.apply(who.earStyle, who.baseSkin, who.earExpression,
            who.previewEars ? EarPreview.age() : time) && state.showHat;
        swayTail(who, state.walkAnimationPos, state.walkAnimationSpeed, time);
        if (state.pose == Pose.SLEEPING) {
            rightArm.yRot = leftArm.yRot = rightLeg.yRot = leftLeg.yRot = 0F;
            rightLeg.zRot = leftLeg.zRot = 0F;
            applyLimbs();
        } else {
            if (who.showOffhand) {
                this.leftArm.xRot = -0.8F;
                this.leftArm.yRot = 0.0F;
                this.leftArm.zRot = 0.0F;
                this.leftSleeve.loadPose(this.leftArm.storePose());
            }
        }
        if (state.pose != Pose.SLEEPING && !state.isUsingItem && !state.isInWater && !state.isPassenger) {
            animateGesture(who.gesture, time - who.gestureStart);
        }
    }

    private final BodyMotion motion = new BodyMotion();

    static float sin(float angle) {
        return Mth.sin(angle);
    }

    private void animateGesture(BoryaGesture gesture, float age) {
        if (gesture == null) return;
        motion.gesture(gesture, age, rightArm.xRot, rightArm.zRot,
            leftArm.xRot, leftArm.zRot, rightLeg.xRot, leftLeg.xRot);
        applyLimbs();
    }

    private void applyLimbs() {
        rightArm.xRot = motion.rightArmX;
        rightArm.zRot = motion.rightArmZ;
        leftArm.xRot = motion.leftArmX;
        leftArm.zRot = motion.leftArmZ;
        rightLeg.xRot = motion.rightLegX;
        leftLeg.xRot = motion.leftLegX;
        this.rightSleeve.loadPose(this.rightArm.storePose());
        this.leftSleeve.loadPose(this.leftArm.storePose());
        this.rightPants.loadPose(this.rightLeg.storePose());
        this.leftPants.loadPose(this.leftLeg.storePose());
    }

    /**
     * Покачивание в покое и на ходу, с переходом к прижатой позе.
     * Амплитуды в градусах: первая кость вокруг вертикали (yRot), вторая и третья вбок (zRot).
     */
    private void swayTail(WalkerRenderState who, float step2, float span, float time) {
        motion.tail(step2, span, time, who.tailBlend, who.pose == Pose.SLEEPING, false, who.earExpression);
        tail1.xRot = motion.tail1X;
        tail1.yRot = motion.tail1Y;
        tail1.zRot = 0;
        tail2.xRot = motion.tail2X;
        tail2.yRot = 0;
        tail2.zRot = motion.tail2Z;
        tail3.xRot = motion.tail3X;
        tail3.yRot = 0;
        tail3.zRot = motion.tail3Z;
    }

}
