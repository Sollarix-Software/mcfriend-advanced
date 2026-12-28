/*
 * Decompiled with CFR 0.152.
 */
package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.McFriend;
import net.donila.friend.client.Heads;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.face.Aim;
import net.donila.friend.face.Clip;
import net.donila.friend.face.Eyes;
import net.donila.friend.face.Face;
import net.donila.friend.face.Faced;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

@ClientOnly
public class FaceLayer<T extends LivingEntity, M extends BipedEntityModel<T>>
extends FeatureRenderer<T, M> {
    private static final Identifier EYES = McFriend.id("textures/entity/peeper_eyes.png");
    private static final Identifier VEIN = McFriend.id("textures/entity/vein.png");

    private static volatile boolean lasers;

    // 1.16.5: RenderLayer.getEntityCutoutNoCull(id) is NOT memoized; the provider's
    // draw() compares layer instances by identity, so the SAME instance must be used
    // for getBuffer() and draw(). Cache one layer per texture.
    private static final RenderLayer EYES_LAYER = RenderLayer.getEntityCutoutNoCull((Identifier)EYES);
    private static final RenderLayer VEIN_LAYER = RenderLayer.getEntityCutoutNoCull((Identifier)VEIN);
    private static BufferBuilder EYE_BUFFER;

    public static void lasers(boolean on) {
        lasers = on;
    }

    public FaceLayer(FeatureRendererContext<T, M> parent) {
        super(parent);
    }

    public void render(MatrixStack pose, VertexConsumerProvider buffers, int packedLight, T who, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        BoryaEntity borya;
        float m;
        int e;
        Faced faced;
        block20: {
            block19: {
                if (!(who instanceof Faced)) break block19;
                faced = (Faced)who;
                if (!who.isInvisible()) break block20;
            }
            return;
        }
        Eyes eye2 = faced.eyes();
        Face face = eye2.face();
        if (face == null) {
            return;
        }
        double scale = (double)face.spread() / 900.0;
        int light = 0xF000F0;
        float blink = eye2.blinkAmount();
        // 1.16.5: the entity Immediate provider's layer/begin dance is unreliable here
        // (getBuffer skips begin() when the shared fallback is already active, so
        // RenderLayer.draw sees !isBuilding and draws nothing). Draw the eye geometry
        // through a self-contained Tessellator buffer with explicit fixed-function
        // state, like the mod's debug renderers, and flush it immediately.
        BufferBuilder eyeBuffer = EYE_BUFFER;
        if (eyeBuffer == null) {
            eyeBuffer = EYE_BUFFER = new BufferBuilder(2048);
        }
        eyeBuffer.begin(7, VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL);
        VertexConsumer buffer = eyeBuffer;
        pose.push();
        ((BipedEntityModel)this.getContextModel()).head.rotate(pose);
        MatrixStack.Entry spot = pose.peek();
        Vec3d point = new Vec3d((double)face.aimX(), (double)face.aimY(), (double)face.aimZ());
        int who2 = eye2.goalsWho();
        if (face.aiming() && who2 >= 0) {
            Vec3d head;
            Entity beast = who.getEntityWorld().getEntityById(who2);
            Vec3d vec3d = head = beast == null ? null : Heads.where(beast, partialTick);
            if (head != null) {
                point = head;
            }
        }
        float[] goals2L = this.whereTo(who, face, point, true, partialTick, headPitch);
        float[] goals2P = this.whereTo(who, face, point, false, partialTick, headPitch);
        EyeMesh.Eye[] eyes = EyeMesh.frame(face, eye2, blink, goals2L, goals2P);
        EyeMesh mesh = new EyeMesh((x, y, z, u, v, brightness, nx, ny, nz) ->
            buffer.vertex(spot.getModel(), x, y, z).color(255, 255, 255, 255).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(brightness).normal(spot.getNormal(), nx, ny, nz).next());
        mesh.drawEye(face, eyes[0], true);
        mesh.drawEye(face, eyes[1], false);
        // Draw through the RenderLayer itself: it owns startDrawing/endDrawing, so the
        // fixed-function state is set up and torn down exactly like the body draw and
        // cannot leak into GUI/menus.
        EYES_LAYER.draw(eyeBuffer, 0, 0, 0);
        if (lasers) {
            for (e = 0; e < 2; ++e) {
                if (eyes[e].bounds() == null) continue;
                this.laser(spot, buffers, eyes[e].bounds(), eyes[e].pupil(), scale, face.lift(), -4.0f - face.ahead() - face.thick(), face.sweep(), e == 0);
            }
        }
        if (who instanceof BoryaEntity && (m = (borya = (BoryaEntity)who).veinScale()) > 0.0f) {
            this.vein(spot, buffers, m);
        }
        pose.pop();
    }

    private void vein(MatrixStack.Entry spot, VertexConsumerProvider buffers, float scale) {
        VertexConsumer buffer = buffers.getBuffer(VEIN_LAYER);
        float h = 1.6f * scale / 2.0f;
        float z = -0.28875f;
        float x0 = (2.4f - h) / 16.0f;
        float x1 = (2.4f + h) / 16.0f;
        float y0 = (-6.4f - h) / 16.0f;
        float y1 = (-6.4f + h) / 16.0f;
        int light = 0xF000F0;
        buffer.vertex(spot.getModel(), x0, y0, z).color(255, 255, 255, 255).texture(0.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(spot.getNormal(), 0.0f, 0.0f, -1.0f).next();
        buffer.vertex(spot.getModel(), x0, y1, z).color(255, 255, 255, 255).texture(0.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(spot.getNormal(), 0.0f, 0.0f, -1.0f).next();
        buffer.vertex(spot.getModel(), x1, y1, z).color(255, 255, 255, 255).texture(1.0f, 1.0f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(spot.getNormal(), 0.0f, 0.0f, -1.0f).next();
        buffer.vertex(spot.getModel(), x1, y0, z).color(255, 255, 255, 255).texture(1.0f, 0.0f).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(spot.getNormal(), 0.0f, 0.0f, -1.0f).next();
    }

    private float[] whereTo(T who, Face face, Vec3d point, boolean left, float partialTick, float headPitch) {
        if (!face.aiming()) {
            return new float[]{face.pupilX(), face.pupilY()};
        }
        float[] corner = Aim.pupil(MathHelper.lerp((double)partialTick, (double)((LivingEntity)who).prevX, (double)who.getX()), MathHelper.lerp((double)partialTick, (double)((LivingEntity)who).prevY, (double)who.getY()) + 1.501, MathHelper.lerp((double)partialTick, (double)((LivingEntity)who).prevZ, (double)who.getZ()), point.x, point.y, point.z, MathHelper.lerpAngleDegrees((float)partialTick, (float)((LivingEntity)who).prevHeadYaw, (float)((LivingEntity)who).headYaw), headPitch, face.eyeSideX(left), face.eyeSideY(left), face.sweep());
        return new float[]{EyeMesh.heldDown(corner[0], face), corner[1]};
    }

    private void laser(MatrixStack.Entry spot, VertexConsumerProvider buffers, Clip.Rect eye, Clip.Rect pupil, double scale, float lift, float z, float sweep, boolean left) {
        VertexConsumer lines = buffers.getBuffer(RenderLayer.getLines());
        EyeMesh.laser((x, y, depth, r, g, dx, dy, dz) ->
            lines.vertex(spot.getModel(), x, y, depth).color(r, g, 64, 255).normal(spot.getNormal(), dx, dy, dz).next(),
            eye, pupil, scale, lift, z, sweep, left);
    }
}
