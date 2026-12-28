package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.donila.friend.McFriend;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.face.Aim;
import net.donila.friend.face.Clip;
import net.donila.friend.face.Eyes;
import net.donila.friend.face.Face;
import net.donila.friend.face.Faced;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

@ClientOnly
public class FaceLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation EYES = McFriend.id("textures/entity/peeper_eyes.png");
    private static final ResourceLocation VEIN = McFriend.id("textures/entity/vein.png");
    private static volatile boolean lasers;

    public static void lasers(boolean on) {
        lasers = on;
    }

    public FaceLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    public void render(
        PoseStack pose,
        MultiBufferSource buffers,
        int packedLight,
        T who,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        if (who instanceof Faced faced && !who.isInvisible()) {
            Eyes eye2 = faced.eyes();
            Face face = eye2.face();
            if (face != null) {
                double scale = face.spread() / 900.0;
                int light = 15728880;
                float blink = eye2.blinkAmount();
                VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(EYES));
                pose.pushPose();
                ((HumanoidModel)this.getParentModel()).head.translateAndRotate(pose);
                Pose spot = pose.last();
                Vec3 point = new Vec3(face.aimX(), face.aimY(), face.aimZ());
                int who2 = eye2.goalsWho();
                if (face.aiming() && who2 >= 0) {
                    Entity beast = who.level().getEntity(who2);
                    Vec3 head = beast == null ? null : Heads.where(beast, partialTick);
                    if (head != null) {
                        point = head;
                    }
                }

                float[] goals2L = this.whereTo(who, face, point, true, partialTick, headPitch);
                float[] goals2P = this.whereTo(who, face, point, false, partialTick, headPitch);
                EyeMesh.Eye[] eyes = EyeMesh.frame(face, eye2, blink, goals2L, goals2P);
                EyeMesh mesh = new EyeMesh((x, y, z, u, v, brightness, nx, ny, nz) ->
                    buffer.addVertex(spot, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(brightness).setNormal(spot, nx, ny, nz));
                mesh.drawEye(face, eyes[0], true);
                mesh.drawEye(face, eyes[1], false);
                if (lasers) {
                    for (int e = 0; e < 2; e++) {
                        if (eyes[e].bounds() != null) {
                            this.laser(spot, buffers, eyes[e].bounds(), eyes[e].pupil(), scale, face.lift(), -4.0F - face.ahead() - face.thick(), face.sweep(), e == 0);
                        }
                    }
                }

                if (who instanceof BoryaEntity borya) {
                    float m = borya.veinScale();
                    if (m > 0.0F) {
                        this.vein(spot, buffers, m);
                    }
                }

                pose.popPose();
            }
        }
    }

    private void vein(Pose spot, MultiBufferSource buffers, float scale) {
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(VEIN));
        float h = 1.6F * scale / 2.0F;
        float z = -0.28875F;
        float x0 = (2.4F - h) / 16.0F;
        float x1 = (2.4F + h) / 16.0F;
        float y0 = (-6.4F - h) / 16.0F;
        float y1 = (-6.4F + h) / 16.0F;
        int light = 15728880;
        buffer.addVertex(spot, x0, y0, z).setColor(-1).setUv(0.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(spot, 0.0F, 0.0F, -1.0F);
        buffer.addVertex(spot, x0, y1, z).setColor(-1).setUv(0.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(spot, 0.0F, 0.0F, -1.0F);
        buffer.addVertex(spot, x1, y1, z).setColor(-1).setUv(1.0F, 1.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(spot, 0.0F, 0.0F, -1.0F);
        buffer.addVertex(spot, x1, y0, z).setColor(-1).setUv(1.0F, 0.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(spot, 0.0F, 0.0F, -1.0F);
    }

    private float[] whereTo(T who, Face face, Vec3 point, boolean left, float partialTick, float headPitch) {
        if (!face.aiming()) {
            return new float[]{face.pupilX(), face.pupilY()};
        }

        float[] corner = Aim.pupil(
            Mth.lerp(partialTick, who.xo, who.getX()),
            Mth.lerp(partialTick, who.yo, who.getY()) + 1.501,
            Mth.lerp(partialTick, who.zo, who.getZ()),
            point.x,
            point.y,
            point.z,
            Mth.rotLerp(partialTick, who.yHeadRotO, who.yHeadRot),
            headPitch,
            face.eyeSideX(left),
            face.eyeSideY(left),
            face.sweep()
        );
        return new float[]{EyeMesh.heldDown(corner[0], face), corner[1]};
    }

    private void laser(Pose spot, MultiBufferSource buffers, Clip.Rect eye, Clip.Rect pupil, double scale, float lift, float z, float sweep, boolean left) {
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        EyeMesh.laser((x, y, depth, r, g, dx, dy, dz) ->
            lines.addVertex(spot, x, y, depth).setColor(r, g, 64, 255).setNormal(spot, dx, dy, dz),
            eye, pupil, scale, lift, z, sweep, left);
    }
}
