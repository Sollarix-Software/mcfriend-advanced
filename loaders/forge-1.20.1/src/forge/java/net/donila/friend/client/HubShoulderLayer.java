package net.donila.friend.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.donila.friend.McFriend;
import net.donila.friend.entity.EarStyle;
import net.donila.friend.forge.hub.HubPresence;
import net.donila.friend.platform.ResourceIds;
import net.minecraft.Util;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** A client-only cosmetic layer. The player renderer supplies the pose, depth and lighting. */
@Mod.EventBusSubscriber(modid = "mcfriend", value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class HubShoulderLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private final ModelPart root = BoryaModel.createBodyLayer().bakeRoot();
    private final BoryaModel model = new BoryaModel(root);
    private final ModelPart scarf = ScarfLayer.createScarf();

    private HubShoulderLayer(PlayerRenderer parent) { super(parent); }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.AddLayers event) {
        if (!HubPresence.enabled()) return;
        for (String type : event.getSkins()) {
            PlayerRenderer renderer = event.getSkin(type);
            if (renderer != null) renderer.addLayer(new HubShoulderLayer(renderer));
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float stride, float movement, float delta, float age, float yaw, float pitch) {
        var look = HubPresence.shoulder(player);
        if (look == null) return;
        boolean left = look.shoulder().equals("left");
        var coat = BoryaSkins.byKey(look.skin());
        long time = Util.getMillis();
        float glance = (float) Math.sin(age * .055F) * .18F;
        model.preview(age, glance, 0, HubWardrobePreview.ears(look), coat.id(), EarStyle.IDLE);
        model.leftLeg.xRot = model.rightLeg.xRot = -1.42F;
        model.leftArm.xRot = model.rightArm.xRot = -.6F;
        pose.pushPose();
        try {
            getParentModel().body.translateAndRotate(pose);
            pose.translate(left ? .37 : -.37, -.20, 0);
            pose.scale(.23F, .23F, .23F);
            root.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(coat.texture())),
                    light, OverlayTexture.NO_OVERLAY);
            if (!"none".equals(look.scarf())) {
                var wool = ResourceIds.vanilla("textures/block/" + look.scarf() + "_wool.png");
                scarf.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(wool)), light, OverlayTexture.NO_OVERLAY);
            }
            model.head.translateAndRotate(pose);
            var vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(McFriend.id("textures/entity/peeper_eyes.png")));
            var spot = pose.last();
            new EyeMesh((a, b, c, u, v, brightness, nx, ny, nz) ->
                    SceneVertices.texture(vertices, spot, a, b, c, u, v, brightness, nx, ny, nz))
                    .preview(glance, 0, time);
        } finally {
            pose.popPose();
        }
    }
}
