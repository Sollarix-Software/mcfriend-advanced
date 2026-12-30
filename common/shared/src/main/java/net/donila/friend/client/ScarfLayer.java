package net.donila.friend.client;

import net.donila.friend.platform.ResourceIds;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.ClientOnly;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

@ClientOnly
final class ScarfLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private final ModelPart scarf;

    ScarfLayer(RenderLayerParent<T, M> parent) {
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
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T who, float swing,
                       float amount, float partial, float age, float yaw, float pitch) {
        if (who.isInvisible()) return;
        String color = who instanceof BoryaEntity ? ((BoryaEntity) who).scarf()
            : who instanceof net.donila.friend.entity.ImpostorActor ? net.donila.friend.module.impostor.ImpostorModule.scarf() : "";
        if (color.isEmpty()) return;
        ResourceLocation texture = ResourceIds.vanilla("textures/block/" + color + "_wool.png");
        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        scarf.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
