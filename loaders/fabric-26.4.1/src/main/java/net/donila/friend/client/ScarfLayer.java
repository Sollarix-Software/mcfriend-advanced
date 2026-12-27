package net.donila.friend.client;

import net.donila.friend.platform.ClientOnly;
import net.minecraft.resources.Identifier;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;

@ClientOnly
final class ScarfLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
    private final ModelPart scarf;

    ScarfLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("scarf", CubeListBuilder.create()
            .texOffs(0, 0).addBox(-4.4F, -0.5F, -3.2F, 8.8F, 2.5F, 6.4F)
            .texOffs(0, 10).addBox(-3, 1.8F, -3.1F, 6, 1.5F, 1)
            .texOffs(16, 10).addBox(-2, 3.2F, -3.0F, 4, 1.5F, 1)
            .texOffs(24, 10).addBox(-1, 4.6F, -2.9F, 2, 1, 1), PartPose.ZERO);
        scarf = LayerDefinition.create(mesh, 32, 16).bakeRoot().getChild("scarf");
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector output, int light, AvatarRenderState state,
                       float yaw, float pitch) {
        String color = ((FaceLayer.State)state).scarf;
        if (state.isInvisible || color.isEmpty()) return;
        Identifier texture = Identifier.fromNamespaceAndPath("minecraft", "textures/block/" + color + "_wool.png");
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        output.submitModelPart(scarf, pose, RenderTypes.entityCutout(texture), light, OverlayTexture.NO_OVERLAY, null);
        pose.popPose();
    }
}
