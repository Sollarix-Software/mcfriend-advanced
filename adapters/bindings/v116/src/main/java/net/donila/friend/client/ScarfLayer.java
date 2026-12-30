package net.donila.friend.client;

import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.platform.ClientOnly;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;

@ClientOnly
final class ScarfLayer<T extends LivingEntity, M extends BipedEntityModel<T>> extends FeatureRenderer<T, M> {
    private final ModelPart scarf;

    ScarfLayer(FeatureRendererContext<T, M> parent) {
        super(parent);
        scarf = createScarf(getContextModel());
    }

    static ModelPart createScarf(BipedEntityModel<?> model) {
        ModelPart scarf = new ModelPart(model, 0, 0);
        scarf.addCuboid(-4.4F, -0.5F, -3.2F, 8.8F, 2.5F, 6.4F);
        scarf.addCuboid(-3, 1.8F, -3.1F, 6, 1.5F, 1);
        scarf.addCuboid(-2, 3.2F, -3.0F, 4, 1.5F, 1);
        scarf.addCuboid(-1, 4.6F, -2.9F, 2, 1, 1);
        return scarf;
    }

    @Override
    public void render(MatrixStack pose, VertexConsumerProvider buffers, int light, T who, float swing,
                       float amount, float partial, float age, float yaw, float pitch) {
        if (!(who instanceof BoryaEntity) || who.isInvisible()) return;
        String color = ((BoryaEntity) who).scarf();
        if (color.isEmpty()) return;
        Identifier texture = new Identifier("minecraft", "textures/block/" + color + "_wool.png");
        pose.push();
        getContextModel().body.rotate(pose);
        scarf.render(pose, buffers.getBuffer(RenderLayer.getEntityCutoutNoCull(texture)), light, OverlayTexture.DEFAULT_UV);
        pose.pop();
    }
}
