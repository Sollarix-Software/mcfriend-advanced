package net.donila.friend.client;

import net.donila.friend.entity.CompanionLooks;

import net.donila.friend.platform.ClientOnly;

import net.donila.friend.entity.WalkerEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.client.model.geom.ModelPart;

@ClientOnly
abstract class CoatModel extends PlayerModel<WalkerEntity> {
    CoatModel(ModelPart root, boolean slim) {
        super(root, slim);
    }

    protected abstract DyeColor coatDye();

    @Override
    public void renderToBuffer(com.mojang.blaze3d.vertex.PoseStack pose, com.mojang.blaze3d.vertex.VertexConsumer vertices,
            int light, int overlay, float red, float green, float blue, float alpha) {
        DyeColor coat = coatDye();
        if (coat != null) {
            float[] color = coat.getTextureDiffuseColors();
            red *= CompanionLooks.tint(color[0]);
            green *= CompanionLooks.tint(color[1]);
            blue *= CompanionLooks.tint(color[2]);
        }
        super.renderToBuffer(pose, vertices, light, overlay, red, green, blue, alpha);
    }
}
