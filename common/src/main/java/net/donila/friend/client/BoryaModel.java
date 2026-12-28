package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.donila.friend.module.emotecraft.BoryaGesture;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Items;

/**
 * Тонкая модель игрока и хвост из трёх костей, потомок {@code body}.
 * Сечение 2×2, длина с кончиком ровно 1 блок. Полоса UV x56…63, y16…47 той же текстуры 64×64.
 */
@ClientOnly
public final class BoryaModel extends PlayerModel<WalkerEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
        ResourceLocation.fromNamespaceAndPath("mcfriend", "borya"), "main");
    /** Покой: назад и чуть вверх, затем загиб. Углы в радианах. */
    /** Сон и плавание: хвост вдоль ног, кончик чуть внутрь. */

    private final ModelPart tail1;
    private final ModelPart tail2;
    private final ModelPart tail3;
    /** Сглаженный вес прижатия на этот кадр, 0…1. */
    private float tailBlend;
    private int coat = -1;

    @Override
    public void renderToBuffer(com.mojang.blaze3d.vertex.PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer vertices,
            int light, int overlay, int color) {
        if (this.coat >= 0 && this.coat < 16) {
            int dye = net.minecraft.world.item.DyeColor.byId(this.coat).getTextureDiffuseColor();
            int red = ((dye >> 16 & 255) * 3 + 255) / 4;
            int green = ((dye >> 8 & 255) * 3 + 255) / 4;
            int blue = ((dye & 255) * 3 + 255) / 4;
            color = color & 0xff000000
                | ((color >> 16 & 255) * red / 255) << 16
                | ((color >> 8 & 255) * green / 255) << 8
                | (color & 255) * blue / 255;
        }
        super.renderToBuffer(pose, vertices, light, overlay, color);
    }

    BoryaModel(ModelPart root) {
        super(root, true);
        this.tail1 = this.body.getChild("tail_1");
        this.tail2 = this.tail1.getChild("tail_2");
        this.tail3 = this.tail2.getChild("tail_3");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = PlayerModel.createMesh(CubeDeformation.NONE, true);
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

    public void prepareMobModel(WalkerEntity who, float step2, float span, float share2) {
        this.rightArmPose = who.isUsingItem() && who.getUseItem().is(Items.BOW) ? ArmPose.BOW_AND_ARROW : ArmPose.EMPTY;
        this.leftArmPose = who.isUsingItem() && who.getUsedItemHand() == InteractionHand.OFF_HAND && who.getUseItem().is(Items.SHIELD) ? ArmPose.BLOCK : ArmPose.EMPTY;
        super.prepareMobModel(who, step2, span, share2);
        float raw = who.tailTuckAmount(share2);
        this.tailBlend = raw * raw * (3.0F - 2.0F * raw);
    }

    public void setupAnim(WalkerEntity who, float step2, float span, float time, float head, float tilt) {
        super.setupAnim(who, step2, span, time, head, tilt);
        this.coat = who instanceof BoryaEntity borya ? borya.coat() : -1;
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
        if (who instanceof BoryaEntity borya && !who.isSleeping() && !who.isUsingItem()
                && !who.isInWater() && !who.isPassenger()) {
            this.animateGesture(borya, time);
        }
        this.swayTail(who, step2, span, time);
    }

    private final BodyMotion motion = new BodyMotion();

    static float sin(float angle) {
        return Mth.sin(angle);
    }

    private void animateGesture(BoryaEntity borya, float time) {
        BoryaGesture gesture = borya.currentGesture();
        if (gesture == null) return;
        motion.gesture(gesture, time - borya.gestureStartedAt(), rightArm.xRot, rightArm.zRot,
            leftArm.xRot, leftArm.zRot, rightLeg.xRot, leftLeg.xRot);
        rightArm.xRot = motion.rightArmX;
        rightArm.zRot = motion.rightArmZ;
        leftArm.xRot = motion.leftArmX;
        leftArm.zRot = motion.leftArmZ;
        rightLeg.xRot = motion.rightLegX;
        leftLeg.xRot = motion.leftLegX;
        this.rightSleeve.copyFrom(this.rightArm);
        this.leftSleeve.copyFrom(this.leftArm);
        this.rightPants.copyFrom(this.rightLeg);
        this.leftPants.copyFrom(this.leftLeg);
    }

    /**
     * Покачивание в покое и на ходу, с переходом к прижатой позе.
     * Амплитуды в градусах: первая кость вокруг вертикали (yRot), вторая и третья вбок (zRot).
     */
    private void swayTail(WalkerEntity who, float step2, float span, float time) {
        motion.tail(step2, span, time, this.tailBlend, who.hasPose(Pose.SLEEPING), false);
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
