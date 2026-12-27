package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.module.exposure.ExposurePose;
import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

@ClientOnly
public class BoryaRenderer extends WalkerRenderer {
    public BoryaRenderer(Context context) {
        super(context, BoryaSkins.byId(BoryaSkins.DEFAULT_ID).texture(), new BoryaModel(BoryaModel.createBodyLayer().bakeRoot()));
        this.addLayer(new FaceLayer(this));
        this.addLayer(new ScarfLayer(this));
        this.addLayer(new HumanoidArmorLayer<>(this,
                ArmorModelSet.bake(ModelLayers.PLAYER_SLIM_ARMOR, context.getModelSet(),
                        HumanoidModel<AvatarRenderState>::new), context.getEquipmentRenderer()));
    }

    @Override
    public Identifier getTextureLocation(AvatarRenderState state) {
        int skin = ((WalkerRenderState)state).baseSkin;
        return (skin >= 0 ? BoryaSkins.byId(skin) : BoryaSkins.get()).texture();
    }

    @Override
    protected int getModelTint(AvatarRenderState state) {
        int color = super.getModelTint(state);
        int coat = ((WalkerRenderState)state).coat;
        if (coat < 0 || coat >= 16) return color;
        int dye = net.minecraft.client.color.ColorLerper.Type.SHEEP.getColor(net.minecraft.world.item.DyeColor.byId(coat));
        int red = ((dye >> 16 & 255) * 3 + 255) / 4;
        int green = ((dye >> 8 & 255) * 3 + 255) / 4;
        int blue = ((dye & 255) * 3 + 255) / 4;
        return color & 0xff000000
                | ((color >> 16 & 255) * red / 255) << 16
                | ((color >> 8 & 255) * green / 255) << 8
                | (color & 255) * blue / 255;
    }

    @Override
    protected void setupRotations(AvatarRenderState state, PoseStack stack, float bodyRot, float scale) {
        super.setupRotations(state, stack, bodyRot, scale);
        stack.rotate(Axis.YP.rotationDegrees(((WalkerRenderState)state).spin));
    }

    @Override
    public Vec3 getRenderOffset(AvatarRenderState state) {
        return state.isCrouching ? new Vec3(0.0, -0.125, 0.0) : super.getRenderOffset(state);
    }

    @Override
    public void extractRenderState(WalkerEntity who, AvatarRenderState state, float partial) {
        Vec3 camera = who instanceof BoryaEntity borya ? ExposurePose.toward(borya) : null;
        if (camera != null && who instanceof BoryaEntity borya) {
            float head = who.yHeadRot;
            float lastHead = who.yHeadRotO;
            float pitch = who.getXRot();
            float lastPitch = who.xRotO;
            try {
                ExposurePose.face(borya, camera);
                super.extractRenderState(who, state, partial);
            } finally {
                who.yHeadRot = head;
                who.yHeadRotO = lastHead;
                who.setXRot(pitch);
                who.xRotO = lastPitch;
            }
        } else {
            super.extractRenderState(who, state, partial);
        }
        ((WalkerRenderState)state).speech = Bubbles.extract(who, state.distanceToCameraSq);
    }

    @Override
    public void submit(AvatarRenderState state, PoseStack pose, SubmitNodeCollector output, CameraRenderState camera) {
        super.submit(state, pose, output, camera);
        Bubbles.submit((WalkerRenderState)state, pose, output, camera);
    }
}
