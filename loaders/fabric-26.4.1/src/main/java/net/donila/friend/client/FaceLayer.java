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
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

@ClientOnly
public class FaceLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private static final Identifier EYES = McFriend.id("textures/entity/peeper_eyes.png");
    private static final Identifier VEIN = McFriend.id("textures/entity/vein.png");
    private static volatile boolean lasers;

    public static void lasers(boolean on) {
        lasers = on;
    }

    public FaceLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    static final class State extends WalkerRenderState {
        Frame face;
        String scarf = "";
    }

    record Frame(Face face, EyeMesh.Eye left, EyeMesh.Eye right, float vein) {}

    static Frame extract(LivingEntity who, float partialTick, float headPitch) {
        if (!(who instanceof Faced faced) || who.isInvisible()) return null;
        Eyes eye2 = faced.eyes();
        Face face = eye2.face();
        if (face == null) return null;
        double scale = face.spread() / 900.0;
        float blink = eye2.blinkAmount();
        Vec3 point = new Vec3(face.aimX(), face.aimY(), face.aimZ());
        int who2 = eye2.goalsWho();
        if (face.aiming() && who2 >= 0) {
            Entity beast = who.level().getEntity(who2);
            Vec3 head = beast == null ? null : Heads.where(beast, partialTick);
            if (head != null) {
                point = head;
            }
        }

        float[] goals2L = whereTo(who, face, point, true, partialTick, headPitch);
        float[] goals2P = whereTo(who, face, point, false, partialTick, headPitch);
        EyeMesh.Eye[] eyes = EyeMesh.frame(face, eye2, blink, goals2L, goals2P);
        return new Frame(face, eyes[0], eyes[1], who instanceof BoryaEntity borya ? borya.veinScale() : 0.0F);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector output, int light, AvatarRenderState state,
                       float yaw, float pitch) {
        Frame frame = ((State)state).face;
        if (frame == null) return;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        output.submitCustomGeometry(pose, RenderTypes.entityCutout(EYES), (spot, buffer) -> {
            EyeMesh mesh = new EyeMesh((x, y, z, u, v, brightness, nx, ny, nz) ->
                buffer.addVertex(spot, x, y, z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(brightness).setNormal(spot, nx, ny, nz));
            mesh.drawEye(frame.face, frame.left, true);
            mesh.drawEye(frame.face, frame.right, false);
        });
        if (lasers) output.submitCustomGeometry(pose, RenderTypes.lines(), (spot, lines) -> {
            Face face = frame.face;
            double scale = face.spread() / 900.0;
            float z = -4.0F - face.ahead() - face.thick();
            laser(spot, lines, frame.left.bounds(), frame.left.pupil(), scale, face.lift(), z, face.sweep(), true);
            laser(spot, lines, frame.right.bounds(), frame.right.pupil(), scale, face.lift(), z, face.sweep(), false);
        });
        if (frame.vein > 0) output.submitCustomGeometry(pose, RenderTypes.entityCutout(VEIN),
                (spot, buffer) -> vein(spot, buffer, frame.vein));
        pose.popPose();
    }

    private void vein(Pose spot, VertexConsumer buffer, float scale) {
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

    private static float[] whereTo(LivingEntity who, Face face, Vec3 point, boolean left, float partialTick, float headPitch) {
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

    private void laser(Pose spot, VertexConsumer lines, Clip.Rect eye, Clip.Rect pupil, double scale, float lift, float z, float sweep, boolean left) {
        EyeMesh.laser((x, y, depth, r, g, dx, dy, dz) ->
            lines.addVertex(spot, x, y, depth).setColor(r, g, 64, 255).setNormal(spot, dx, dy, dz).setLineWidth(1.0F),
            eye, pupil, scale, lift, z, sweep, left);
    }
}
